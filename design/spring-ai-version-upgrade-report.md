# Spring AI 版本升级对比报告

核对日期为 2026 年 11 月 27 日。报告以 `spring-ai-demo` 当前的 Spring AI **2.0.2** 为起点，对比 **2.0.3 GA** 和 **2.1.0 GA**。1.1.x → 2.0.0 的变化作为迁移背景。项目影响来自源码和配置核对，构建、数据库和实际模型验证列在验收章节。

## 当前实现 · 2026-12-07

仓库已使用 Spring AI 2.1.0 和 Spring Boot 4.2.0。本轮按下表迁移已有源码，保留各章 HTTP 路由与 SSE 事件格式。

| 范围 | 已迁移的 API |
|---|---|
| 第04章 | 使用 `AssistantMessage.getReasoning()` 识别推理阶段。正文仍优先输出，推理部件只触发状态提示。 |
| 第05、08、14、17章 | 使用 `SessionAdvisors`、`SessionService` 和 `EventFilter`。第05、17章用内存仓库，第08、14章用 JDBC Session Starter。第17章保留 `legacy=true` 作为消息窗口与轮次压缩的对照入口。 |
| 第11、14章 | 通过 `ChatClient.tools(ToolCallbackProvider)` 注册现有 MCP 工具。第14章使用 `TokenTextSplitter.builder()` 创建默认分词器。 |
| 第18、20章 | 共用的 MCP 目录客户端通过 `CallToolRequest.builder()` 创建工具请求。 |

第08、14章启动时从旧 `SPRING_AI_CHAT_MEMORY` 表一次性导入可读的系统、用户和助手文本。导入保留原会话 ID 和顺序，已有目标会话优先，迁移记录与导入写在同一事务。旧表留作回退，删除新会话后重启不会重复导入。切换前应停止旧版进程。

带弃用检查的全量干净构建通过。隔离 PostgreSQL 测试验证了旧会话导入、消息顺序、删除后重启及旧表保留。初级篇数据库冒烟、高级篇回归，以及 JDK 17 下第04章的推理状态与失败 SSE 检查均通过，使用本地模型协议桩。

## 1. 版本与升级路线

| 路线 | 依赖组合 | 主要收益 | 需要验证 |
|---|---|---|---|
| 当前仓库 | Spring AI 2.0.2、Spring Boot 4.0.5、Java 17 | 14 个章节基于 Spring AI 2.0 API。根 POM 统一导入 Spring AI BOM。 | 记录当前构建和接口行为，供两条路线对照。 [根 POM](../pom.xml) |
| 2.0.2 → 2.0.3 | Spring AI BOM 2.0.3。先以现有 Boot 父版本做兼容验证。 | 获取 13 项安全修复，以及部分向量库和模型用量修复。 | 全量构建、现有章节及补丁引入的行为变化。 [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) · [2.0.3 发布记录](https://github.com/spring-projects/spring-ai/releases/tag/v2.0.3) |
| 2.0.2 或 2.0.3 → 2.1.0 | Spring AI BOM 2.1.0、Spring Boot 4.2.x。Boot 4.2.0 的最低 Java 版本为 17。 | 包含 2.0.3 的安全修复，并新增消息部件、Session Memory、DecisionModel、Responses API 和 Modern MCP。 | Boot 依赖与自动配置、流式协议、结构化输出、JDBC、pgvector 和 MCP。 [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) · [Boot 系统要求](https://docs.spring.io/spring-boot/system-requirements.html) |

如果近期目标是补齐框架安全修复，优先评估 2.0.3。教学目标包含 Session Memory、工具参数流或 Modern MCP 时，可以从 2.0.2 直接验证 2.1.0。两条路线都应先用现有模型、配置和数据库建立同一套行为基线。 [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/)

### 上游发布标签中的依赖版本

| Spring AI | Spring Boot | OpenAI Java SDK | MCP Java SDK | Anthropic Java SDK | 来源 |
|---|---|---|---|---|---|
| 2.0.2 | 4.1.2 | 4.80.0 | 2.1.0 | 2.72.0 | [v2.0.2 POM](https://github.com/spring-projects/spring-ai/blob/v2.0.2/pom.xml#L234-L241) |
| 2.0.3 | 4.1.3 | 4.101.0 | 2.1.0 | 2.75.0 | [v2.0.3 POM](https://github.com/spring-projects/spring-ai/blob/v2.0.3/pom.xml#L234-L241) |
| 2.1.0 | 4.2.0 | 4.101.0 | 2.2.0 | 3.8.0 | [v2.1.0 POM](https://github.com/spring-projects/spring-ai/blob/v2.1.0/pom.xml#L248-L255) |

表中是上游项目在各发布标签声明的版本。本仓库的 Boot 由根 POM 的 parent 管理，当前仍是 4.0.5。2.0.3 补丁路线应核对实际 Maven 依赖树和运行结果，尤其是课程的 OpenAI 兼容接口和 OkHttp 定制。 [根 POM](../pom.xml) · [教学日志配置](../course-common/src/main/java/dev/learning/common/AiLoggingConfiguration.java)

## 2. 2.0.2 → 2.0.3 补丁差异

| 差异点 | 升级前后 | 升级动作与本项目影响 |
|---|---|---|
| 安全修复 | 官方公告列出 13 项修复，涵盖提示词在 WARN 日志泄露、文档解析资源消耗、向量库过滤与查询、Redis 缓存隔离等。 | 用发布公告和安全公告核对部署实际引入的组件。课程自己的 `SimpleLoggerAdvisor` 和 HTTP 请求体 DEBUG 日志由应用配置控制，回归时分别检查框架日志和教学日志。 [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) · [教学日志配置](../course-common/src/main/java/dev/learning/common/AiLoggingConfiguration.java) |
| Redis 语义缓存 | `SemanticCacheAdvisor` 现在必须接收 `SemanticCacheScopeResolver`。同一作用域共享缓存，空作用域跳过缓存。没有 resolver Bean 时，自动配置不注册 Advisor。 | 使用可信的用户或租户标识生成作用域。需要按系统提示词隔离时，将该维度纳入作用域。核对自定义缓存的上下文哈希方法和旧缓存的失效。当前课程依赖不含 Redis 语义缓存。 [CVE-2026-59417 公告](https://spring.io/security/cve-2026-59417/) · [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-0-2) |
| Anthropic、Bedrock Converse 输入用量 | `Usage.getPromptTokens()` 和 `gen_ai.usage.input_tokens` 现在包含缓存读写 token。Anthropic 的总 token 口径也随之更新。同步和流式都受影响。 | 若用这些供应商的应用曾手工把缓存 token 加回输入用量，应移除加算。仓库第 09 章用智谱兼容接口，回归其现有用量和健康检查即可。 [2.0.3 升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-0-3) · [第 09 章配置](../chapter-09-observability/src/main/resources/application.properties) |
| Tika 文本提取 | 默认最多提取 10,000,000 个字符，超限会抛出 `IllegalStateException`。传入自定义 `ContentHandler` 的构造方式仍由处理器控制限额。 | 文档导入应用应明确超限处理。第 07、14 章当前直接接收文本并切分，没有走 Tika 提取路径。 [2.0.3 升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-0-3) · [第 07 章入库控制器](../chapter-07-rag/src/main/java/dev/learning/chapter/KnowledgeController.java) · [第 14 章入库控制器](../chapter-14-assistant/src/main/java/dev/learning/chapter/KnowledgeController.java) |
| Typesense 过滤 | 字符串过滤值改用反引号包裹，含反引号的值被拒绝。日期过滤转为 Unix 毫秒时间戳。 | Typesense 用户更新过滤值和断言。课程使用 pgvector。 [2.0.3 升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-0-3) · [第 07 章配置](../chapter-07-rag/src/main/resources/application.properties) |
| PgVectorStore | 维度未设置时跳过向量大小校验。 | 第 07、14 章都显式配置了 1024 维。用现有 pgvector 表验证入库和查询，并检查模型输出维度与表定义一致。 [2.0.3 发布记录](https://github.com/spring-projects/spring-ai/releases/tag/v2.0.3) · [第 07 章配置](../chapter-07-rag/src/main/resources/application.properties) · [第 14 章配置](../chapter-14-assistant/src/main/resources/application.properties) |
| 图像生成观测 | 发布记录补充了缺失的 Micrometer 图像指标。 | 图像生成应用可以核对指标基线。第 12、14 章把图片作为聊天输入，回归重点是视觉请求序列化。 [2.0.3 发布记录](https://github.com/spring-projects/spring-ai/releases/tag/v2.0.3) · [第 12 章控制器](../chapter-12-vision/src/main/java/dev/learning/chapter/LessonController.java) |

**文档小节与修复版本有出入。** 官网升级说明将 Redis 语义缓存的强制作用域要求列在 2.0.2 小节，安全公告将 2.0.2 列为受影响版本，并将 2.0.3 和 2.1.0 列为对应开源分支的修复版本。本报告按安全公告的版本范围记录这项升级。 [CVE-2026-59417 公告](https://spring.io/security/cve-2026-59417/) · [2.0.2 升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-0-2)

## 3. 2.0.x → 2.1.0 框架差异

| 领域 | 2.0.x | 2.1.0 | 升级点 |
|---|---|---|---|
| 消息结构 | 正文、媒体、工具调用分别表示，推理常由供应商元数据或专用类型提供。 | `getParts()` 返回有序 `MessagePart`，能保留交错的文本、推理、工具调用、工具结果、媒体和未知供应商内容。 | 推理改从 `getReasoning()` 读取。通过 builder 修改媒体或工具调用，访问器返回不可变列表。消息相等性会比较部件，媒体也参与比较。检查消息去重、集合键和序列化。 [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0) |
| 流式工具参数 | 应用多依赖正文增量或完整工具调用。 | 支持的供应商提供带索引的 partial `ToolCallPart`，并在同一索引发出完整调用。 | 进度展示可以读部分参数。执行工具、聚合和记忆使用完整调用。自行实现 `ChatModel` 时要发出完整部件。纯正文 `.stream().content()` 可继续使用。 [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0) |
| 完成原因与结构化输出 | 应用判断供应商的完成原因字符串，过滤响应可能表现为解析错误或空结果。 | `FinishReasonCategory` 提供统一分类。过滤响应的正文为空或转换失败时，`entity()` 抛出 `ContentFilteredException`，`responseEntity()` 可携带原响应和空实体。 | 区分普通解析错误、供应商过滤和应用护栏拒绝。`GuardrailRefusalException` 是 `ContentFilteredException` 的子类。结构化校验 Advisor 遇到过滤响应时不再重复请求。 [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0) |
| 会话记忆 | `MessageWindowChatMemory` 配合仓库与 Advisor，将选中的历史消息放入提示词。 | Session API 以事件日志存会话，模型上下文由视图构建。支持按轮次压缩历史、摘要、召回和保留工具轨迹。旧 `ChatMemory` 及相关 Advisor、仓库在 2.1 弃用，计划在 3.0 移除。 | 2.1 可先继续使用旧实现。迁移时核对会话 ID、窗口语义、清理操作及 JDBC 旧数据。 [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0) · [Session Memory 迁移](https://docs.spring.io/spring-ai/reference/api/chat-memory.html#chat-memory-migration) |
| Agent 工具循环 | `ChatClient` 的 `ToolCallingAdvisor` 负责工具执行。2.0.1 已引入每轮单工具 40 次、总调用 150 次的默认限制。 | 新增工具调用人工确认和护栏拒绝标记。工具需要确认时，应用可以取得待决定的调用，收集审批结果后继续。 | 第 13、14 章的 Java 循环限制的是模型决策轮数，可将其与框架的工具次数限制和审批流程分别验收。 [2.0.1 升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-0-1) · [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) · [第 13 章 AgentController](../chapter-13-agent/src/main/java/dev/learning/chapter/AgentController.java) |
| DecisionModel | 项目用 `ChatClient.entity(Decision.class)` 生成带 `action` 和 `argument` 的结构化对象。 | `DecisionModel` 针对预设候选进行是非、选择或评分，提供结果概率。首批实现为 OpenAI、Ollama、System One，也可用于 RAG 过滤、重排和工具选择。 | 可用来判断预设动作或评估文档相关性。第 13、14 章的自由文本参数和最终报告仍需要能生成文本的模型或独立生成步骤。 [DecisionModel 升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0) · [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) |
| OpenAI | `OpenAiChatModel` 调用 Chat Completions。 | 新增 `OpenAiResponsesChatModel`，可配置 `spring.ai.openai.chat.api=responses`。Chat Completions 仍为默认。 | 课程使用智谱的 OpenAI 兼容地址。先回归现有 `/chat/completions`；如演示 Responses，单独确认供应商支持 `/v1/responses`、流式和工具调用。 [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) · [课程公共配置](../course-common/src/main/resources/course-defaults.properties) |
| MCP | 课程使用 Streamable HTTP，第 11 章连第 10 章的 `/mcp`，第 14 章有可选 MCP profile。 | MCP Java SDK 2.2.0 增加 2026-07-28 无状态协议支持，请求携带协议版本和能力，无初始化握手和会话。现有协议仍受支持。 | 先验证现有链路。演示新协议时，服务端设 `spring.ai.mcp.server.protocol=MODERN`，客户端连接设 `spring.ai.mcp.client.streamable-http.connections.learning.protocol=MODERN`。 [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) · [第 10 章配置](../chapter-10-mcp-server/src/main/resources/application.properties) · [第 11 章配置](../chapter-11-mcp-client/src/main/resources/application.properties) · [第 14 章 MCP 配置](../chapter-14-assistant/src/main/resources/application-mcp.properties) |
| 向量库与切分 | 课程用 `VectorStore.add()` 生成嵌入，按文本构造 `SearchRequest`，使用稳定的片段 ID。 | 11 种向量库支持通过 `upsert()` 写入预计算的嵌入，以及 `similaritySearch(float[], SearchRequest)` 查询。切分器支持可选的片段重叠。PgVectorStore 保留文档自身的 `distance` 元数据。 | 当前入库可以继续走 `add()`。采用预计算向量时核对模型和维度，处理重切分留下的旧片段。如果需要相似度，读取 `Document.getScore()`，分值越高越相似。 [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) · [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0) |

供应商适配还有几处容易被遗漏。Anthropic 和 Bedrock Converse 的同步响应各收敛为一个 `Generation`，Google GenAI 每个候选返回一个 `Generation`。原来遍历多个结果找 thinking 或读取 Gemini 的 `isThought` 的代码应改读推理部件。OpenAI Chat Completions 会保留兼容服务返回的自定义完成原因，原来用 `null` 识别未知原因的代码需要调整。Bedrock `requestParameters` 扩为 `Map<String, Object>`，显式声明为 `Map<String, String>` 的调用要更新。若已在 2.1 RC2 试用 Modern MCP 的程序化补全，GA 将补全处理器挂到 prompt 或 resource template 上，可用 `withCompletionHandler`。 [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0)

## 4. Anthropic 专项迁移

这部分适用于增加 Claude 接入或升级已有 Anthropic 应用。目前课程通过 OpenAI Starter 调用智谱，Anthropic 专项迁移可以作为独立的供应商适配任务。 [课程公共依赖](../course-common/pom.xml) · [课程公共配置](../course-common/src/main/resources/course-defaults.properties)

| 层面 | 旧实现 → 2.0.0-M3 官方 SDK 接入 | 2.0.x → 2.1.0 SDK 3.x |
|---|---|---|
| SDK、依赖与构造 | 原 `AnthropicApi` 及其嵌套 DTO 移除，手动构造模型改用 `AnthropicChatModel.builder()`，底层调用改用 SDK 的 `AnthropicClient`。现有 Starter 坐标和普通 `ChatClient` 调用可沿用。 | 迁到 SDK **3.x**，迁移指南给出的 API 版本为 **2026-10-21**。直接调用 SDK 时核对消息内容 builder、角色联合类型，以及 HTTP 请求选项返回的 `Optional`。 |
| 请求选项与默认值 | 默认 `maxTokens` 从 **500** 调到 **4096**。直接使用 `ChatModel` 时，请求选项整组替换模型默认选项。用 `chatModel.getOptions().mutate()` 实现局部覆盖。 | 移除模型默认值和请求选项上的 `temperature`、`topP`、`topK`，包括显式默认值和旧的 `.options` 别名。保留的兼容方法和属性已弃用，设置值会被忽略并产生 WARN。 |
| 鉴权与重试 | SDK 负责重试，使用 `spring.ai.anthropic.max-retries`，默认 2 次重试。原模型专用的 `RetryTemplate` 接入迁到 SDK 配置。 | API Key 请求头由 `X-Api-Key` 改为 `Authorization: Bearer`。核对网关转发、请求头白名单、鉴权拦截器和日志脱敏。 |
| 缓存、引用、限流 | 缓存相关类型迁至 `org.springframework.ai.anthropic`；`CitationDocument` 改名为 `AnthropicCitationDocument`。原 `AnthropicRateLimit` 的处理迁到 SDK 限流异常和响应头。 | 如从 2.0.2 直接升到 2.1.0，输入用量口径同时包含缓存 token，已有成本统计要避免重复叠加。 |
| 推理和工具往返 | 原会话和响应可能依赖独立 thinking generation、Anthropic 专用消息及相关元数据。 | 同步响应采用单个 `Generation`，按内容块顺序保留 `ReasoningPart`、工具调用和未知供应商部件。推理签名随原部件回传。旧记忆恢复的消息在回传时会丢失原 thinking 块，长会话需专门验证。 |

来源为 [Anthropic 官方迁移指南](https://docs.spring.io/spring-ai/reference/api/chat/anthropic-migration.html) · [Spring AI 2.1 升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0)。

**SDK 版本记载差异。** 官网迁移指南写的是 **3.4.0**，Spring AI **v2.1.0 发布标签的 POM 声明为 3.8.0**。发布标签中的 Anthropic 模块依赖 `anthropic-java-core`，由 Spring AI 提供基于 OkHttp 的 HTTP 客户端。可在引入 Anthropic 的模块运行 `mvn dependency:tree -Dincludes=com.anthropic:anthropic-java-core` 核对项目实际解析的版本。 [Anthropic 官方迁移指南](https://docs.spring.io/spring-ai/reference/api/chat/anthropic-migration.html) · [v2.1.0 根 POM](https://github.com/spring-projects/spring-ai/blob/v2.1.0/pom.xml#L248-L255) · [v2.1.0 Anthropic 模块 POM](https://github.com/spring-projects/spring-ai/blob/v2.1.0/models/spring-ai-anthropic/pom.xml#L22-L36)

官方 SDK 接入后，可通过 `AnthropicChatOptions` 使用 Anthropic Skills、内置 Web Search、服务级别、推理地域和原生结构化输出。验收新接入时应使用目标模型验证选项支持情况，并分别验证普通对话、流式、限流、工具调用往返和缓存用量。 [Anthropic 官方迁移指南](https://docs.spring.io/spring-ai/reference/api/chat/anthropic-migration.html)

## 5. 仓库升级清单

| 优先级 | 范围 | 需要做的改动或核查 | 验收标准 |
|---|---|---|---|
| 版本升级 | 根 POM、`course-common` | 2.0.3 路线改 `spring-ai.version`；2.1.0 路线同时更新 Boot 父版本到 4.2.x。核对 BOM 解析、Spring MVC/WebFlux、OkHttp 客户端定制器和自动配置。沿用 Java 17 作为实际构建和运行环境验证。 | 全 reactor `mvn verify` 通过，入口可启动，OpenAI 兼容请求仍使用测试桩预期路径。 [根 POM](../pom.xml) · [教学日志配置](../course-common/src/main/java/dev/learning/common/AiLoggingConfiguration.java) |
| 2.1 兼容 | 第 04 章流式 | 当前 `LessonController` 读取 OpenAI 的 `reasoningContent` 元数据。2.1 将其判定迁到 `output.getReasoning()`，只用推理存在与否触发一次状态事件。保留正文先于状态判定的处理顺序。 | 用含推理及正文增量的桩响应验证 `status`、`token`、`done`，正文拼接正确，推理不进入正文。用错误流验证 `failure`。 [第 04 章控制器](../chapter-04-streaming/src/main/java/dev/learning/chapter/LessonController.java) · [官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-1-0) |
| 2.1 兼容 | 第 03、13、14 章结构化输出 | 复核 `entity()` 返回值及异常分支。当前共享 `ApiErrors` 将普通上游异常转成 502。若课程需要向调用者区分模型过滤，明确对应的错误契约后再增加处理。 | 覆盖成功对象、普通无效 JSON、过滤且无可转换实体。响应不暴露上游原文。Agent 被过滤时不能把拒绝当成下一步动作。 [第 03 章控制器](../chapter-03-structured/src/main/java/dev/learning/chapter/LessonController.java) · [共享错误处理](../course-common/src/main/java/dev/learning/common/ApiErrors.java) |
| 2.1 兼容 | 第 06、10、11、14 章工具与 MCP | 维持现有工具声明和 Streamable HTTP 配置做回归。Modern MCP 可作为单独 profile，配套准备服务端和客户端配置。 | 本地工具执行有真实 tool 回合；第 11 章能从第 10 章发现和调用工具；第 14 章启用 `mcp` profile 时也能调用。 [冒烟测试](../scripts/smoke.py) · [GA 公告](https://spring.io/blog/2026/11/20/spring-ai-2-1-0-GA-available-now/) |
| 数据迁移 | 第 05、08、14 章会话 | 基础升级先验证旧 Advisor 和 JDBC 仓库。采用 Session Memory 时，第 05 章验证内存实现，第 08、14 章迁 JDBC 并制定旧会话保留策略。 | 同 ID 记忆命中、异 ID 隔离、删除成功。第 08、14 章在应用重启后仍能读到自己的会话。 [第 05 章配置](../chapter-05-memory/src/main/java/dev/learning/chapter/MemoryConfiguration.java) · [第 08 章配置](../chapter-08-persistence/src/main/java/dev/learning/chapter/MemoryConfiguration.java) · [第 14 章控制器](../chapter-14-assistant/src/main/java/dev/learning/chapter/MemoryController.java) |
| 兼容与功能演示 | 第 07、14 章 RAG | 保留现有 1024 维 pgvector 配置，验证导入覆盖、过滤、来源和阈值。独立演示预计算向量或片段重叠时，升级语料版本并处理旧片段。 | 同文档重复导入不会增加重复片段，长文替换为短文后无旧尾段，搜索结果带来源。 [第 07 章控制器](../chapter-07-rag/src/main/java/dev/learning/chapter/KnowledgeController.java) · [第 14 章控制器](../chapter-14-assistant/src/main/java/dev/learning/chapter/KnowledgeController.java) |
| 全量回归 | 第 01、02、09、12、13、14 章 | 验证单轮对话、Prompt 模板、观测和限流、图片上传、Agent 上限与综合界面。第 12、14 章核对图像请求序列化，第 14 章核对 SSE 收尾。 | HTTP 状态和字段符合原契约，工具和 Agent 无重复执行，图片和 SSE 通过章节请求与对应页面验证。 [冒烟测试](../scripts/smoke.py) |

### Session Memory 的代码和数据迁移

| 2.0.x 用法 | 2.1 Session Memory 用法 |
|---|---|
| `MessageChatMemoryAdvisor.builder(chatMemory)` | `SessionAdvisors.builder(sessionService)`，由 `spring-ai-session-advisor` 提供。 |
| `ChatMemory.CONVERSATION_ID` | `MemoryAdvisor.CONVERSATION_ID` 使用同一个键值，或者使用 `SessionAdvisors.session(conversationId)`。 |
| `MessageWindowChatMemory.maxMessages` | 按轮次选择会话视图或配置压缩。应重新定义测试中保留的轮次、工具结果和摘要边界。 |
| `ChatMemoryRepository`、`InMemoryChatMemoryRepository` | `SessionRepository`、`InMemorySessionRepository`。 |
| `JdbcChatMemoryRepository`、`spring-ai-starter-model-chat-memory-repository-jdbc` | `JdbcSessionRepository`、`spring-ai-starter-model-session-jdbc`，可复用应用的 PostgreSQL 数据源。 |
| `chatMemory.clear(id)` | 使用 `SessionService.delete(id)` 实现现有删除入口。直接写入消息前先建立会话。 |

旧 `SPRING_AI_CHAT_MEMORY` 表和 Session 表各自存储数据，切到 Session 后不会自动读到旧会话。需要延续历史时，先备份并抽样导入旧表可读消息，保留会话 ID 和消息顺序，按既有窗口能恢复的内容设定验收预期。如果只迁课程演示数据，可从新会话开始。数据库验收应覆盖迁移前写入、迁移后读取、重启、删除和回退。回退使用原应用及旧表，切换后写入的新事件需要单独决定如何处理。 [Session Memory 迁移](https://docs.spring.io/spring-ai/reference/api/chat-memory.html#chat-memory-migration)

## 6. 实施顺序与验收

1. **记录 2.0.2 基线。** 在当前依赖下构建并执行冒烟，记录关键接口结果、请求格式和数据库行为。
2. **提交版本变更和必要的兼容修订。** 补丁路线先验证 2.0.3。2.1 路线同步修改 Boot 和 Spring AI 版本，优先处理实际编译或运行差异及第 04 章的推理进度，然后复跑同一套用例。
3. **单独验证存量数据和真实供应商。** 使用已有 2.0.x 数据的 PostgreSQL 测试实例运行第 07、08、14 章，覆盖空库初始化和已有数据两种场景。用配置好的智谱测试环境验证普通对话、工具调用、流式首字与结束、Vision 和 embedding 维度。
4. **按课程目标增加新特性。** Session Memory、Modern MCP、Responses API、DecisionModel 和预计算向量可以分开引入。每项更新对应的章节说明、`requests.http` 和受影响的冒烟断言。

从仓库根目录执行以下验收命令。数据库用例需要 pgvector Compose 和应用使用同一套数据库配置。 [仓库运行说明](../AGENTS.md) · [Compose 配置](../compose.yaml) · [冒烟测试](../scripts/smoke.py)

```bash
mvn verify
python3 scripts/smoke.py
docker compose up -d --wait
python3 scripts/smoke.py --database
```

现有冒烟脚本启动真实应用进程，模型端由本地 OpenAI 协议桩提供，并覆盖工具回合、基本 SSE、MCP 发现与执行。数据库路径还覆盖 pgvector 和 JDBC 重启续聊。推理片段、过滤响应、自定义完成原因、存量库跨版本和真实供应商能力需要补充对应场景。切换模型接口时也要单独验证请求与响应协议。 [冒烟测试](../scripts/smoke.py)

## 7. 1.1.x → 2.0.0 迁移背景

| 领域 | 2.0 主要变化 | 从 1.x 升级要处理 |
|---|---|---|
| 框架与 JSON | Spring Boot 4、Spring Framework 7、Jackson 3，公共 API 增加 JSpecify 空值标注。 | 核对自定义 JSON 序列化、`JsonMapper` 定制与空值契约。 |
| 选项与 YAML | 选项为 builder 创建的不可变对象。配置属性移除旧的 `.options` 层。模型默认选项的访问器推荐用 `getOptions()`。 | 检查旧属性键、可变 setter 和直接 `ChatModel` 调用中的选项覆盖。 |
| 工具和结构化输出 | 工具执行从各模型内部上移到 `ChatClient` 的 `ToolCallingAdvisor`。旧 `FunctionCallback` 和 `internalToolExecutionEnabled` 移除，支持按需暴露工具与结构化输出校验重试。 | 迁到 `ToolCallback`，由 `ChatClient` 管理工具循环，或在直接调用 `ChatModel` 时自行执行工具回合。 |
| 供应商与 MCP | OpenAI 实现收敛到 `spring-ai-openai`，Anthropic 改用厂商 SDK。MCP Java SDK 升到 2.0，Spring WebMVC/WebFlux 传输进入 Spring AI，默认传输切到 Streamable HTTP。 | 核对被移除的 Starter、类名、属性、MCP 注解包与传输依赖。 |
| JDBC 会话表 | 旧 ChatMemory JDBC 表新增 `sequence_id` 并用它排序。 | 1.x 创建的表须补列、按旧顺序回填并建索引。这是 1.x → 2.0 的表结构迁移。2.1 的 Session Memory 建立另一套存储。 |

来源为 [Spring AI 2.0 GA 发布公告](https://spring.io/blog/2026/06/12/spring-ai-2-0-0-GA-available-now/) · [2.0.0 官方升级说明](https://docs.spring.io/spring-ai/reference/upgrade-notes.html#upgrading-to-2-0-0)。
