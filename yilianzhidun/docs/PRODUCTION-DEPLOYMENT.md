# 生产部署准备说明

## 组件

`docker-compose.prod.yml` 包含 PostgreSQL 16、Redis 7、MinIO、AI 服务、Spring Boot API 和 PC Web。微信小程序通过备案 HTTPS API 域名访问后端，不部署在容器内。

## 启动前

1. 复制 `.env.production.example` 为部署平台的密钥配置；不得提交实际 `.env`。
2. 使用 KMS/HSM 或部署平台 Secret 注入 JWT、主密钥、数据库、Redis、对象存储和第三方凭证。
3. 将 `CORS_ALLOWED_ORIGINS` 设置为实际 PC 管理后台 HTTPS 源，不允许通配符。
4. 在网关或负载均衡器终止 TLS，并只暴露 Web/HTTPS；数据库、Redis、MinIO 和后端均保持私网。
5. 首次启动会执行幂等 PostgreSQL 建表脚本，不会生成演示账号或患者数据。

## 重要边界

- Redis 已接入登录令牌会话存储，支持主动注销和改密后全会话失效；生产环境通过 `auth.session-store=redis` 启用。
- MinIO 已接入正式对象存储适配器。文件进入适配器前使用随机 SM4 数据密钥加密，数据密钥再由主密钥封装；在真实 MinIO 环境完成联调前不得宣称已通过院方部署验收。
- FISCO BCOS、微信、地图、人脸与 AI 正式服务必须使用院方批准账号完成联调。
- 上线前必须将 Docker 镜像版本固定为内部制品摘要并进行漏洞扫描；示例 compose 中的公共镜像标签仅用于部署准备。
