# Spring AI 核心调用时序图

<!-- sequence-viewer: {"initialZoom": 0.71, "sourceMap": "spring-ai-sequence-source-map.json"} -->

基于本仓库 Spring AI **2.0.2**，与[核心类图](../class-diagrams/spring-ai-core-class-relationships.md)配套阅读。

打开[离线交互页面](../spring-ai-core-sequences.html)，采用与类图一致的紧凑布局：场景横向平铺，超出部分隐藏；通过左右按钮或方向键切换；导航标签支持连续拖动、惯性滚动，点击标签选择场景，选中标签自动移入可见范围。画布填满剩余高度，支持适应整图、100%、Shift + 滚轮缩放、工具栏折叠、浏览器全屏、屏幕全屏和 SVG 导出；分享时保留完整的 `sequence-diagrams/` 模块目录（包含运行库、许可证与 Markdown 快照）。以下 Mermaid 源码可直接编辑。

参与者保留完整类名，按文字自然宽度扩展，避免单词中间断行；使用标准 65 SVG 单位框高，随页面缩放同比例显示。初始统一按参考图的 71% 展示，场景切换保留当前比例，较长图通过画布滚动查看；需要查看全图时主动点击“适应画布”。

实线箭头表示同步调用或订阅回调，虚线箭头表示方法返回；异步投递使用开放箭头 `-)`（本组图没有独立的消息队列投递）；`loop` 表示重复，`alt` 表示分支。图中省略观测、重试和供应商 SDK 转换细节。Advisor 按 order 从小到大进入，返回时按嵌套顺序退出；各图独立说明一个场景，不代表所有 Advisor 必须一起配置。

## 1. 同步调用：从请求配置到文本结果

`call()` 创建响应规格，读取 `content()` 等终结方法时执行请求。图中 A、B 表示按顺序配置的两个 BaseAdvisor；终端 Advisor 调用模型。

```mermaid
sequenceDiagram
    autonumber
    actor App as nowrap: 应用
    participant Client as nowrap: ChatClient / 请求规格
    participant Spec as nowrap: CallResponseSpec
    participant Chain as nowrap: CallAdvisorChain
    participant A as nowrap: BaseAdvisor A
    participant B as nowrap: BaseAdvisor B
    participant Terminal as nowrap: ChatModelCallAdvisor
    participant Model as nowrap: ChatModel
    participant API as nowrap: 模型服务
    App->>Client: prompt().user(...).call()
    Client-->>App: CallResponseSpec
    App->>Spec: content()
    Spec->>Chain: nextCall(request)
    Chain->>A: adviseCall(request, chain)
    A->>A: before(request, chain)
    A->>Chain: nextCall(增强后的请求)
    Chain->>B: adviseCall(request, chain)
    B->>B: before(request, chain)
    B->>Chain: nextCall(增强后的请求)
    Chain->>Terminal: adviseCall(request, chain)
    Terminal->>Model: call(Prompt)
    Model->>API: 发送消息与选项
    API-->>Model: 模型响应
    Model-->>Terminal: ChatResponse
    Terminal-->>Chain: ChatClientResponse
    Chain-->>B: 下游响应
    B->>B: after(response, chain)
    B-->>Chain: 处理后的响应
    Chain-->>A: 下游响应
    A->>A: after(response, chain)
    A-->>Chain: 处理后的响应
    Chain-->>Spec: ChatClientResponse
    Spec-->>App: 首个 Generation 的文本
```

## 2. 流式调用：订阅与增量输出

以下为不含工具调用的正常完成路径；图中 Flux 代表组装的订阅链，不是新增业务类。创建 Publisher 时的方法返回逐层省略，只展开订阅后的响应信号。`Flux` 是惰性的，订阅后才执行请求；分块不保证与单个 token 一一对应。错误或取消会终止流，不能视为正常完成。

```mermaid
sequenceDiagram
    autonumber
    actor App as nowrap: 应用 / Web 框架
    participant Spec as nowrap: StreamResponseSpec
    participant Flux as nowrap: Flux / 订阅链
    participant Chain as nowrap: StreamAdvisorChain
    participant Advisor as nowrap: StreamAdvisor
    participant Terminal as nowrap: ChatModelStreamAdvisor
    participant Model as nowrap: ChatModel
    participant API as nowrap: 模型服务
    App->>Spec: stream().content()
    Spec-->>App: Flux 字符串流（此时不请求模型）
    App->>Flux: subscribe(subscriber)
    Flux->>Chain: 订阅时执行 nextStream(request)
    Chain->>Advisor: adviseStream(request, chain)
    Advisor->>Chain: nextStream(增强后的请求)
    Chain->>Terminal: adviseStream(request, chain)
    Terminal->>Model: stream(Prompt)
    Model->>API: 流式模型请求
    loop 每个响应分块
        API->>Model: 增量响应事件
        Model->>Terminal: onNext(ChatResponse)
        Terminal->>Advisor: onNext(ChatClientResponse，经链传播)
        Advisor->>Flux: onNext(处理后的分块，经链传播)
        Flux->>App: onNext(文本片段)
    end
    API->>Model: 流结束事件
    Model->>Flux: onComplete（沿下游响应流传播）
    Flux->>App: onComplete()
    Note over Advisor,Model: MessageChatMemoryAdvisor 在聚合完整响应后写入记忆
```

## 3. 会话记忆：读历史、存用户消息、存模型回复

依据 `MessageChatMemoryAdvisor.before/after` 与 `MessageWindowChatMemory.get/add`。本仓库第 5 章将窗口配置为 12 条；裁剪保留系统消息并按用户轮次边界处理，因此窗口不一定恰好保留 12 条。

```mermaid
sequenceDiagram
    autonumber
    actor App as nowrap: 应用
    participant Advisor as nowrap: MessageChatMemoryAdvisor
    participant Memory as nowrap: MessageWindowChatMemory
    participant Repo as nowrap: ChatMemoryRepository
    participant Next as nowrap: 下游 Advisor 链 / 模型
    App->>Advisor: 请求进入 adviseCall（含 conversationId）
    Advisor->>Memory: get(conversationId)
    Memory->>Repo: findByConversationId(id)
    Repo-->>Memory: 历史消息
    Memory-->>Advisor: 历史消息
    Advisor->>Advisor: 避免重复拼接历史，系统消息移到最前
    Advisor->>Memory: add(id, 最后用户或工具响应消息)
    Memory->>Repo: findByConversationId(id)
    Repo-->>Memory: 已存消息
    Memory->>Memory: 合并消息并裁剪窗口
    Memory->>Repo: saveAll(id, processedMessages)
    Repo-->>Memory: 完成
    Memory-->>Advisor: 完成
    Advisor->>Next: nextCall(带历史的请求)
    Next-->>Advisor: ChatClientResponse
    Advisor->>Advisor: after：提取 AssistantMessage
    Advisor->>Memory: add(id, assistantMessages)
    Memory->>Repo: findByConversationId(id)
    Repo-->>Memory: 已存消息
    Memory->>Memory: 合并消息并裁剪窗口
    Memory->>Repo: saveAll(id, processedMessages)
    Repo-->>Memory: 完成
    Memory-->>Advisor: 完成
    Advisor-->>App: 响应沿上游返回
```

用户消息在模型调用前保存；模型调用失败时不能假定用户消息也已回滚。Repository 可替换为内存或 JDBC 实现，ChatMemory 也不等于完整聊天记录。

## 4. 工具调用：模型决策、回调执行、多轮循环

此图描述 **ToolCallingAdvisor 控制循环** 的路径。工具选项不适用时 Advisor 直接放行；适用时每轮复制下游链，执行实际工具的是应用侧回调。模型返回工具名与参数，不直接执行 Java 方法。

```mermaid
sequenceDiagram
    autonumber
    participant Up as nowrap: 上游 Advisor / ChatClient
    participant Advisor as nowrap: ToolCallingAdvisor
    participant Next as nowrap: 下游链 / ChatModel
    participant API as nowrap: 模型服务
    participant Manager as nowrap: DefaultToolCallingManager
    participant Callback as nowrap: ToolCallback
    participant Tool as nowrap: Java 方法 / 函数 / MCP 服务
    Up->>Advisor: adviseCall(request, chain)
    loop 至少调用一次模型；有工具调用且未提前结束则继续
        Advisor->>Next: chain.copy(this).nextCall(request)
        Next->>API: Prompt + 工具定义
        API-->>Next: 文本或工具调用（名称、参数）
        Next-->>Advisor: ChatClientResponse
        alt 响应含可执行工具调用
            Advisor->>Manager: executeToolCalls(完整轮次历史, response)
            loop 本次响应的工具调用
                Manager->>Callback: call(toolInput, toolContext)
                Callback->>Tool: 执行本地逻辑或远端调用
                Tool-->>Callback: 执行结果
                Callback-->>Manager: 序列化结果
            end
            Manager-->>Advisor: ToolExecutionResult
            alt returnDirect 为 true
                Advisor->>Advisor: 用工具结果构造响应并结束循环
            else 继续交给模型
                Advisor->>Advisor: 更新历史，包含助手工具调用与 ToolResponseMessage
            end
        else 无工具调用
            Advisor->>Advisor: 结束循环
        end
    end
    Advisor-->>Up: 汇总 usage 后返回最终响应
```

`ToolCallLimitExceededException` 会被 Advisor 转为单个 Generation 并结束循环；其余错误的处理取决于具体回调和异常策略。`returnDirect` 路径不会再调用模型。默认顺序下记忆 Advisor 在工具 Advisor 外层，不随每轮工具调用重复执行。

## 5. RAG：QuestionAnswerAdvisor 自动检索增强

此图对应类图中的框架扩展点，需配置 `QuestionAnswerAdvisor`。它将检索内容加入用户消息，并将文档写入响应 metadata；空结果不会自动跳过模型调用。

```mermaid
sequenceDiagram
    autonumber
    participant Up as nowrap: ChatClient / 上游链
    participant QA as nowrap: QuestionAnswerAdvisor
    participant Store as nowrap: PgVectorStore
    participant Embed as nowrap: EmbeddingModel
    participant DB as nowrap: PostgreSQL + pgvector
    participant Next as nowrap: 下游链 / ChatModel
    Up->>QA: adviseCall(request, chain)
    QA->>QA: before(request, chain)
    QA->>QA: 从用户问题与过滤条件构建 SearchRequest
    QA->>Store: similaritySearch(searchRequest)
    Store->>Embed: embed(query)
    Embed-->>Store: 查询向量
    Store->>DB: 向量相似度检索 + 元数据过滤
    DB-->>Store: 匹配记录
    Store-->>QA: List of Document
    QA->>QA: 拼接上下文，增强用户消息
    QA->>QA: context 保存 qa_retrieved_documents
    QA->>Next: nextCall(增强后的请求)
    Next-->>QA: ChatClientResponse
    QA->>QA: after：文档写入 ChatResponse metadata
    QA-->>Up: 带检索文档 metadata 的响应
```

## 6. 本仓库 RAG：固定语料入库

第 7 章 `KnowledgeController` 显式调用 VectorStore，然后自己组装 Prompt；没有使用上图的 QuestionAnswerAdvisor。图中入库为 `/knowledge/ingest` 固定语料路径；`/knowledge/documents` 另有先按 source 删除旧片段再写入的步骤。

```mermaid
sequenceDiagram
    autonumber
    actor User as nowrap: 调用方
    participant Controller as nowrap: KnowledgeController
    participant Splitter as nowrap: TokenTextSplitter
    participant Store as nowrap: PgVectorStore
    participant Embed as nowrap: EmbeddingModel
    participant DB as nowrap: PostgreSQL + pgvector
    User->>Controller: POST /knowledge/ingest
    Controller->>Splitter: apply(documents)
    Splitter-->>Controller: 文档片段
    Controller->>Controller: 设置固定 UUID 与元数据
    Controller->>Store: add(chunks)
    Store->>Embed: 文档批量向量化
    Embed-->>Store: 文档向量
    Store->>DB: upsert 片段、元数据与向量
    DB-->>Store: 完成
    Store-->>Controller: 完成
    Controller-->>User: chunks 数量
```

## 7. 本仓库 RAG：显式检索与有依据的问答

衔接第 6 图的已入库片段；此请求独立发起，不代表每次问答都会执行入库。无匹配资料时直接返回，不调用模型。

```mermaid
sequenceDiagram
    autonumber
    actor User as nowrap: 调用方
    participant Controller as nowrap: KnowledgeController
    participant Store as nowrap: PgVectorStore
    participant Embed as nowrap: EmbeddingModel
    participant DB as nowrap: PostgreSQL + pgvector
    participant Client as nowrap: ChatClient / Advisor 链 / 模型
    User->>Controller: POST /knowledge/ask
    Controller->>Store: similaritySearch(query, topK, threshold=0.3)
    Store->>Embed: embed(query)
    Embed-->>Store: 查询向量
    Store->>DB: 检索相似片段
    DB-->>Store: 匹配记录
    Store-->>Controller: hits
    alt 无匹配片段
        Controller-->>User: 资料不足，无法回答 + 空 sources
    else 有匹配片段
        Controller->>Controller: 组装 sources 与带片段 ID 的 context
        Controller->>Client: system(...).user(Consumer).call().content()
        Client-->>Controller: answer
        Controller-->>User: Answer(answer, sources)
    end
```

## 错误路径与省略边界

同步图展示正常返回；模型、向量化或数据库异常沿调用栈传播，图中不展开重试、HTTP 异常映射及事务回滚。流式图省略 `onError` 和订阅取消：错误终止流并通过 `onError` 通知订阅者，取消不等于 `onComplete`；不保证写入完整助手记忆。工具限额与 `returnDirect` 的提前结束见第 4 图说明。未画出的错误路径不代表系统具有自动恢复或幂等保证。

## 源码核对与阅读入口

框架流程核对本机 Maven 缓存中的 2.0.2 sources JAR：`spring-ai-client-chat`（DefaultChatClient、BaseAdvisor、ChatModelCallAdvisor、ChatModelStreamAdvisor、MessageChatMemoryAdvisor、ToolCallingAdvisor）、`spring-ai-model`（MessageWindowChatMemory）、`spring-ai-vector-store-advisor`（QuestionAnswerAdvisor）。另核对 `spring-ai-model` 的 `DefaultToolCallingManager.executeToolCalls/executeToolCall`（按响应中的工具顺序执行），以及 `spring-ai-pgvector-store` 的 `PgVectorStore.doAdd/doSimilaritySearch/getQueryEmbedding`。向量存储图省略观测包装和 JDBC 细节。

仓库入口：[第 1 章同步调用](../../chapter-01-chat/src/main/java/dev/learning/chapter/LessonController.java)、[第 4 章流式调用](../../chapter-04-streaming/src/main/java/dev/learning/chapter/LessonController.java)、[第 5 章窗口配置](../../chapter-05-memory/src/main/java/dev/learning/chapter/MemoryConfiguration.java)、[第 6 章工具入口](../../chapter-06-tools/src/main/java/dev/learning/chapter/LessonController.java)、[第 7 章 RAG](../../chapter-07-rag/src/main/java/dev/learning/chapter/KnowledgeController.java)。

## 类与方法源码导航

通过 IDEA 的 **Tools → Open Class Diagram with Source Navigation…** 打开本页 HTML，使用支持时序图链接的新版 Diagram Source Navigator。参与者上下两端的类名与消息中的方法名可点击，链式调用中的不同方法各自定位。普通浏览器点击时显示使用提示。映射见 [时序图符号映射](spring-ai-sequence-source-map.json)，返回值、模型服务、订阅事件和概念步骤通过 reason 明确排除；不将其伪装为 Java 声明。继承方法映射到真实声明类，重载使用完整擦除参数类型。

重新生成：

```bash
python3 <render-sequence-diagrams 技能目录>/scripts/render_diagrams.py design/spring-ai-core-sequences.md --overwrite
```

初始比例和映射文件由本文顶部 sequence-viewer 配置读取；修改 Mermaid 后需同步更新映射 sourceHash 与对应标签，旧映射会拒绝生成。HTML 中 source-map、图数据、资源中的 Markdown 与映射快照一同交付。SVG 导出保留链接元数据，IDEA 的授权会话仍需从 HTML 建立。
