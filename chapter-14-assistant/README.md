# 第14章：综合知识助手

## 学习目标

完成本章后，能解释并运行「综合知识助手」，并完成一个小步改造。

## 准备与启动

先从仓库根目录启动数据库：`docker compose up -d --wait`。使用 embedding-3 的1024维输出；更换维度需迁移或重建向量表。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-14-assistant
```

本章监听 `http://localhost:8114`。浏览器打开这个地址体验页面。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/MemoryController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

综合项目集中提供会话+只读工具、RAG 和两种 Agent 接口，网页提供统一入口。同时提供 SSE、截图理解、JDBC 窗口记忆与 Actuator。启动第10章后，以 `SPRING_PROFILES_ACTIVE=mcp ./scripts/run.sh chapter-14-assistant` 启用远程 MCP 接口。Agent 的 search 动作可检索真实向量库。

## 运行与观察

先入库：`curl -X POST http://localhost:8114/knowledge/ingest`。

```bash
curl -sS http://localhost:8114/conversations/demo/chat \
  -H 'Content-Type: application/json' \
  -d '{"question": "帮我查询rag课程并说明怎么开始"}'
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

先入库；页面可切换对话、知识问答、工作流和Agent；不同会话上下文分开。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

为 Agent 报告增加可验证的来源列表。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第14章](../exercises/answers/14.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。

## 综合能力接口

- `/stream?question=...`：SSE，复用第4章事件格式。
- `/vision`：上传截图，单独使用 ZHIPU_VISION_MODEL。
- `/mcp/tools`、`/mcp/chat`：启用 mcp profile 后可用，先启动第10章。
- `/actuator/health`、`/actuator/metrics`：健康与运行指标。
- 会话通过 JDBC 持久化事件，重启后仍可恢复模型上下文。旧表导入策略沿用[第8章](../chapter-08-persistence/README.md)。

网页提供核心对话与检索入口，流式及截图也可分别打开第4、12章页面体验，或通过本章 requests.http 调用。

## 导入自己的笔记

`POST /knowledge/documents` 接收 `documentId` 与 `text`，可导入纯文本或 Markdown。相同 documentId 会替换旧片段；教学实现先删后写，中间失败需重新导入。最大10万字符，资料内容会发送给云端 Embedding。示例请求见 requests.http。
