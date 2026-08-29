# 腾讯云学生机部署手册（Ubuntu 20.04 LTS）

## 目标拓扑

Ubuntu 20.04 LTS 单机运行 Nginx HTTPS 网关、Vue Web、Spring Boot、AI 服务、MySQL 8.4、Redis、MinIO 和 Vault。仅 80/443 暴露公网；MySQL、Redis、MinIO 和后端 API 均只在 Docker 私有网络中通信。Vault 仅绑定服务器 `127.0.0.1:8200`，远程管理需使用 SSH 隧道。

自签证书只适合竞赛联调。微信开发者工具可临时关闭合法域名校验，但正式小程序审核必须使用已备案域名和受信任 HTTPS 证书，不能使用公网 IP、自签证书或测试号替代。

## 服务器准备

建议最低 4 核、8 GB 内存、80 GB 云硬盘。安全组仅开放 SSH 管理来源、TCP 80 和 TCP 443。不要向公网开放 3306、6379、8200、9000、9001 或 8088。

当前服务器公网地址为 `124.221.246.197`。腾讯云安全组只需保留来自可信管理地址的 22，以及公网 80、443。请关闭公网入站 3306、6379、8545、9000；数据库、缓存、模拟链和对象存储均通过 Docker 私有网络访问。

安装 Docker Engine、Compose 插件、Git、OpenSSL 和 curl，然后上传项目。执行：

```bash
cp .env.production.example .env.production
chmod 600 .env.production
# 在服务器本地填写随机密钥和公网 IP
chmod +x deploy/*.sh
./deploy/host-preflight.sh
./deploy/deploy.sh
./deploy/vault-bootstrap.sh
./deploy/health-check.sh
```

Vault 初始化文件包含恢复密钥和根令牌。初始化完成后立即从服务器移出并分别离线保管，不得提交到 Git。当前应用按照既定要求从环境变量取值；Vault 已作为独立密钥服务部署，后续可使用 Vault Agent 将动态凭证渲染到内存文件，再逐步取消 `.env.production` 中的长期业务密钥。

## 微信测试号

将测试号 `AppID`、`AppSecret` 写入服务器 `.env.production`，并将 `WECHAT_MOCK_ENABLED=false`。在没有测试号时保持模拟模式，不得把模拟登录描述成真实微信登录。小程序联调 API 地址设置为 `https://公网IP`；开发者工具需要临时勾选“不校验合法域名、web-view 和 TLS 版本”。

## FISCO BCOS

当前正式链适配器尚未取得节点和机构证书，因此默认 `BLOCKCHAIN_ENABLED=false`、`BLOCKCHAIN_ADAPTER=mock`。拿到节点材料后，将 `config.toml` 和证书放到服务器 `deploy/fisco/`，权限设为 600，再启用正式适配器。现有 `BlockchainService` 仍包含模拟实现，在正式适配器完成前不得将 `BLOCKCHAIN_ENABLED` 改为 `true`。

## 备份

至少每日执行 `./deploy/backup.sh`，它会备份 MySQL、MinIO 和 Vault 文件卷并保留七天。该脚本产生的是本地备份，仍必须加密后复制到另一存储位置。恢复演练应在独立环境执行，不要直接覆盖线上卷。

## 上线前替换项

- 公网 IP 和自签证书替换为备案域名与受信任证书。
- 微信测试号替换为完成认证的小程序主体和正式服务器域名。
- AI 模拟模式仅在获得合规审批和正式 API 凭证后关闭。
- FISCO BCOS 模拟适配器替换为真实 SDK 适配器并完成合约、证书和节点验证。
- `.env.production` 长期密钥逐步迁移为 Vault Agent 动态注入。
