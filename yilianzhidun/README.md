# 医链智盾 · MedTrust Link

面向患者、医生、护士、医院管理、科室管理和监管人员的可信医疗转诊平台。

## 产品组成

- `miniprogram/`：Vue 3 + uni-app 微信小程序，多角色移动业务端。
- `frontend/`：Vue 3 PC 管理后台。
- `backend/`：Spring Boot 统一 API、权限、状态机、审计和加密服务。
- `ai-service/`：医疗辅助问答适配服务；输出不构成诊断或治疗建议。
- `docker-compose.prod.yml`：PostgreSQL、Redis、MinIO、API、AI 与 Web 生产编排模板。

## 安全边界

- 生产环境不使用默认 JWT 密钥、H2 控制台、演示数据或详细 SQL 参数日志。
- 数据权限只从登录身份和服务端组织关系计算，不信任前端提交的用户身份字段。
- 医疗文本与附件采用加密存储，关键操作写入审计日志。
- 微信、地图、人脸、联盟链和 AI 正式能力必须使用院方批准的生产适配器；未配置时不得宣称真实接入。
- 禁止在仓库提交真实患者数据、生产密码、API 密钥或微信 AppSecret。

## 本地开发

1. 双击 `start-miniprogram-backend.cmd` 启动 8081 开发 API。
2. 双击 `start-miniprogram-dev.cmd` 编译微信开发版。
3. 微信开发者工具导入 `miniprogram/dist/dev/mp-weixin`。
4. 生产构建与六角色验收步骤见 `docs/mini-program-review/WECHAT-DEVTOOLS-PREVIEW.md`。

本地开发使用虚构演示数据；不得录入真实患者信息。生产配置见 `docs/PRODUCTION-DEPLOYMENT.md`。

## 源码构建入口

- 网页端：frontend/，执行 npm ci && npm run build。
- 后端：backend/，Windows 执行 mvnw.cmd test，Linux/macOS 执行 ./mvnw test。
- 小程序：miniprogram/，先复制 .env.production.example 为本地 .env.production，再执行 npm ci && npm run build:mp-weixin。
- AI 服务：ai-service/，执行 python -m pip install -r requirements.txt && uvicorn main:app。
- 演示 API：https://124.221.246.197:8443/api。

真实 .env.production、密钥、数据库和构建产物不属于源码交付内容。

运行后端测试前，必须在当前进程设置 MEDICAL_MASTER_KEY 和 MEDICAL_LEGACY_MASTER_KEY 为两个不同的非生产测试值；测试结束后立即清除。
## 质量验证

在 PowerShell 中执行：

```powershell
.\scripts\run-regression.ps1
.\scripts\validate-production-config.ps1 -EnvFile .env.production
```

审核资料位于 `docs/mini-program-review/`。其中包含待院方、法务和微信主体补充确认的占位项。
