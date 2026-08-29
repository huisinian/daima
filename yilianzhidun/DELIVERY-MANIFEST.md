# 医链智盾源码交付清单

## 交付范围

- 源码基线：source-unified-20260829-v8
- GitHub 目标：huisinian/daima/yilianzhidun
- 整理日期：2026-08-30
- 组件：backend、frontend、miniprogram、ai-service、data/rag、deploy、scripts、sql、docs
- Maven Wrapper：Apache Maven Wrapper 3.3.4，only-script 分发，固定 Maven 3.9.11，不提交 Wrapper JAR

## 明确排除

数据库文件、真实密钥和证书、真实环境文件、缓存、构建产物、依赖目录、JAR、ZIP、旧版本、历史备份、运行日志、上传文件、Office/PDF/PPT 临时材料均不进入本仓库。

## 验证摘要

- 后端：Java 21；Maven clean test package 通过；45 个测试，0 失败，0 错误，0 跳过；测试使用仅存在于测试进程的两把非生产测试密钥。
- 网页端：登录、产品壳、核心页面、患者数据、病历详情、视觉安全共 6 项契约检查通过；Vite 生产构建通过。
- 小程序：契约检查、微信生产构建、构建产物检查通过；产物 API 地址确认为 https://124.221.246.197:8443/api。
- AI 服务：python -m py_compile main.py 通过。
- 安全：禁止文件扫描通过；50 MB 大文件扫描通过；私钥头 0；高熵敏感赋值 0；环境示例敏感项均使用占位符。
- 清理：构建后已删除交付副本中的 node_modules、target、dist 和 __pycache__。

## 已知依赖审计项

- 网页端 npm 锁定依赖：8 个已知漏洞（3 中危、5 高危）。
- 小程序 npm 锁定依赖：40 个已知漏洞（14 低危、12 中危、14 高危）。
- 未执行可能引入破坏性升级的 npm audit fix --force；后续应在独立升级分支中逐项评估和回归。

## 说明

小程序患者工作台实际渲染 components/CareHome.vue。交付前已修正契约检查器，使其验证真实渲染组件中的“立即拨打 120”安全提示，避免因组件拆分产生误报。