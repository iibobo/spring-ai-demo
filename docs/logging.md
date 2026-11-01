# 全局 AI 调用日志

公共模块的 `AiLoggingConfiguration` 为全部使用模型的章节统一配置日志，默认输出到控制台。第10章仅提供 MCP Server，没有模型调用，不会产生 AI 日志。

## 观察两层日志

1. **`SimpleLoggerAdvisor`**：查看 Advisor 链中的提示词、记忆上下文和模型响应。通过 `ChatClientBuilderCustomizer` 注册，既覆盖公共 ChatClient，也覆盖第5、8、14章自行创建的会话客户端。
2. **`dev.learning.ai.http`**：在底层 OkHttp 拦截器中记录实际 HTTP 方法、地址、最终 JSON、响应状态和耗时。包含 Spring AI 补充的输出格式指令、model、messages、tools 等实际发送的字段，也覆盖 Embedding 请求。

Advisor 的执行阶段与最终 HTTP 序列化阶段不同。核对真实参数时，以 `LLM request JSON` 为准。日志中的工具调用会产生多次 HTTP 请求，这是正常的模型—工具往返。

## 第3章：核对 StudyPlan

```bash
./scripts/run.sh chapter-03-structured
```

另一个终端：

```bash
curl http://localhost:8103/plan \
  -H 'Content-Type: application/json' \
  -d '{"question":"用3个步骤学习Spring AI"}'
```

在应用控制台搜索：

- `SimpleLoggerAdvisor`：Spring AI 请求与响应。
- `LLM request JSON`：在最终 messages 中找 `topic`、`steps`、`estimatedHours` 及 Schema/格式要求。
- `LLM HTTP response`：核对 `status` 和 `elapsedMs`。

## 关闭或单独调整

可在根目录 `.env` 中配置（IDE 启动时设置同名环境变量）：

```bash
# 只保留最终 HTTP 参数，关闭 Advisor 提示词与响应日志
AI_PROMPT_LOG_LEVEL=OFF
AI_HTTP_LOG_LEVEL=DEBUG
```

将两者都设为 `OFF`，即可关闭这两类内容日志；普通 Spring Boot INFO 日志保留。修改后重启应用。共享文件通过 `spring.config.import` 导入，直接在章节 application.properties 重复设置同名 logging.level 可能被覆盖，推荐使用上述环境变量。

如需写入文件，可使用 Spring Boot 自带配置：

```bash
LOGGING_FILE_NAME=logs/chapter-03-structured.log ./scripts/run.sh chapter-03-structured
```

HTTP 日志不输出请求头，也移除 URL 的用户信息与查询参数；JSON 最多输出64 KiB，超出部分标记 truncated，一次性、双工和非 JSON 请求体跳过。请求体及 Advisor 响应仍会包含用户输入与文档内容，适合本机学习时开启。HTTP 日志不会读取响应体，因此不阻塞或提前消费 SSE。

## 本地验证

构建后执行：

```bash
python3 scripts/check_logging.py
```

脚本使用本机协议桩和临时密钥，检查最终 JSON 中的 StudyPlan 字段、会话客户端日志、流式响应与关闭开关，不调用智谱云端。

实现参考：[Spring AI Advisor](https://docs.spring.io/spring-ai/reference/api/advisors.html)、[HTTP 客户端扩展点](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/openai/http/okhttp/OpenAiHttpClientBuilderCustomizer.html)。

验证结果：2026-11-01，全模块 Maven verify 成功；上述4项本地运行检查全部通过，未调用智谱云端。
