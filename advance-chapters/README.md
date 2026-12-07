# Spring AI 高级教程

学完[初级篇](../README.md#逐章学习)后，继续完善同一个开发者知识助手。六章使用同一个 Maven 模块和可执行 JAR，各自通过 Spring profile 启动。课程设计与前置知识见[高级教程路线图](../docs/advanced-learning-plan.md)。

| 章节 | 端口 | 本地依赖 |
| --- | --- | --- |
| [15 · RAG 评估基线](chapter-15/README.md) | 8115 | pgvector |
| [16 · 模块化 RAG 与入库更新](chapter-16/README.md) | 8116 | pgvector |
| [17 · Advisor 链与会话上下文](chapter-17/README.md) | 8117 | 进程内会话仓库 |
| [18 · 受控工具调用与 MCP](chapter-18/README.md) | 8118 | PostgreSQL、内置 MCP Server |
| [19 · 可恢复的工作流与 Agent](chapter-19/README.md) | 8119 | PostgreSQL |
| [20 · 可观测性与进阶综合项目](chapter-20/README.md) | 8120 | pgvector、内置 MCP Server |

## 本地验收

在仓库根目录用 JDK 25 执行：

```bash
docker compose up -d --wait
mvn -Padvanced -pl advance-chapters -am package
python3 scripts/smoke_advanced.py
```

回归脚本依次启动六章，使用本地 OpenAI 协议桩、真实 PostgreSQL/pgvector 和真实 MCP HTTP 传输。默认复用本机 Compose 数据库，回归数据使用 `_smoke` 后缀隔离，任务和确认使用随机 ID，测试可重复执行。也可通过 `DB_URL`、`DB_USER` 和 `DB_PASSWORD` 指向独立测试数据库。离线桩按预置规则应答，模型回答的正确性还要做语义评估。

## 单章运行

```bash
# 例如第16章
./scripts/run.sh chapter-16
# 已构建时，直接启动指定章
java -jar advance-chapters/target/advance-chapters-1.0.0-SNAPSHOT.jar --spring.profiles.active=chapter-16
```

手动做离线实验时，可在另一终端启动 `python3 scripts/smoke_advanced.py --serve-model 8180`。然后给上述 `java -jar` 命令设置 `ZHIPU_API_KEY=local-stub ZHIPU_BASE_URL=http://127.0.0.1:8180`，再执行该章的 HTTP 请求。

手动运行模型实验前，按[环境准备](../docs/setup.md)配置智谱密钥。第18章只查询本地目录、操作本地进度和验证 MCP，无需模型密钥。第17–20章的 HTTP 教学接口用本地 Basic Auth。示例使用 `alice:alice-local`、`bob:bob-local`，可分别通过 `ADVANCED_ALICE_PASSWORD` 和 `ADVANCED_BOB_PASSWORD` 覆盖。服务仅监听本机。任务用已认证的用户名划定归属，身份验证使用本地固定凭证演示。正式部署应接入应用身份系统和 TLS。

根项目在 JDK 25 及以上自动包含高级模块。仅学习初级篇时可用 JDK 17，或在高版本 JDK 上运行 `mvn -P '!advanced' verify`。
