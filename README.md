# Spring AI 逐章实践：开发者知识助手

为熟悉 Spring Boot 的 Java 开发者准备。每章独立启动：完整示例 → 中文讲解 → HTTP 调用 → 小步练习 → 参考答案。最终整合会话、工具、RAG 与 Agent。

## 快速开始

课程使用 Spring AI 2.1.0 和 Spring Boot 4.2.0。第 1–14 章需要 JDK 17+，Maven 需要 3.6.3+。编译进阶模块的 Java 源码需要 JDK 25 或更高版本。已适配当前 Maven 路径 `/Users/simon/Developer/apache-maven-3.6.3/bin/mvn`，也可用 `MAVEN_CMD` 覆盖。

```bash
cp .env.example .env
# 编辑 .env 填入自己的智谱通用 API Key；不要把密钥发到聊天中。
./scripts/run.sh chapter-01-chat
```

另一个终端：

```bash
curl http://localhost:8101/chat -H 'Content-Type: application/json' \
  -d '{"question":"用一句话解释Spring AI"}'
```

首次构建需要联网下载依赖。脚本在根目录加载 `.env`，构建所选模块及公共模块，然后启动可执行 jar；无需先 install 公共模块。IDE 运行 Application 时，需自行设置环境变量，Spring 不会自动读取 `.env`。

## 逐章学习

1. [单轮调用](chapter-01-chat/README.md) — 端口 8101
2. [提示词模板](chapter-02-prompts/README.md) — 端口 8102
3. [结构化输出](chapter-03-structured/README.md) — 端口 8103
4. [SSE 流式响应](chapter-04-streaming/README.md) — 端口 8104
5. [会话记忆](chapter-05-memory/README.md) — 端口 8105
6. [Java 工具调用](chapter-06-tools/README.md) — 端口 8106
7. [文档入库与 RAG](chapter-07-rag/README.md) — 端口 8107
8. [JDBC 持久化记忆](chapter-08-persistence/README.md) — 端口 8108
9. [监控与效果评估](chapter-09-observability/README.md) — 端口 8109
10. [MCP Server](chapter-10-mcp-server/README.md) — 端口 8110
11. [MCP Client](chapter-11-mcp-client/README.md) — 端口 8111
12. [截图理解](chapter-12-vision/README.md) — 端口 8112
13. [工作流与 Agent](chapter-13-agent/README.md) — 端口 8113
14. [综合知识助手](chapter-14-assistant/README.md) — 端口 8114

建议每次只运行正在学习的章节；第11章需同时运行第10章。端口均绑定本机。

学完第14章后，可继续运行[高级篇第15–20章](advance-chapters/README.md)，练习 RAG 评估、会话上下文、工具权限、工作流恢复和可观测性。各章的前置知识与验收目标见[高级教程路线图](docs/advanced-learning-plan.md)。

## 数据库与模型配置

第7、8、14章需要：

```bash
docker compose up -d --wait
# 学完后停止，保留卷中的数据
docker compose down
```

数据库在 localhost:5433。密码仅供本机学习，可用 DB_PASSWORD 覆盖；Compose 与应用必须使用相同值。第7、14章分别使用独立向量表，第8、14章使用 JDBC 会话事件表。

聊天默认 `glm-5.3-flash`，向量默认 `embedding-3`（1024维），视觉默认 `glm-4.6v`。它们都可以通过 `.env` 改为账户实际开放的模型。通用 API 调用单独计费，不使用 Coding Plan 额度。项目通过 Spring AI 的 OpenAI 兼容客户端连接智谱，并没有向 OpenAI 发请求。

## 验证与复习

```bash
/Users/simon/Developer/apache-maven-3.6.3/bin/mvn verify
# 本地协议模拟冒烟测试，不消耗模型额度；依赖已打包 jar
python3 scripts/smoke.py
# 数据库已启动时，增加真实 pgvector / JDBC 与综合章检查
python3 scripts/smoke.py --database
# 启动第7章并入库后，执行真实模型评估；会消耗调用额度
python3 scripts/evaluate.py --base http://localhost:8107
```

离线冒烟验证协议及应用行为，不能代表智谱真实模型效果。真实模型和数据库验证状态见 [验证记录](docs/verification.md)。

阅读 [环境准备](docs/setup.md)、[学习安排](docs/learning-plan.md)、[全局日志](docs/logging.md) 和 [官方资料与版本](docs/references.md)。
