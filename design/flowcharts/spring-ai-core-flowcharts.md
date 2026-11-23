# Spring AI 核心流程图

基于本仓库使用的 Spring AI **2.0.2**。从第 1 章的聊天请求出发，沿着 `ChatClient → Advisor 链 → ChatModel → 模型服务` 阅读。流式输出、工具调用、会话记忆和 RAG 各有独立子图，可按需跳读。[项目依赖版本](../../pom.xml) · [Spring AI ChatClient 参考文档](https://docs.spring.io/spring-ai/reference/api/chatclient.html)

[打开离线交互页面](../spring-ai-core-flowcharts.html)。移动页面时，请同时保留`flowcharts/` 模块目录。浏览器内可切图、收起工具栏、适应画布、用 Shift + 滚轮缩放、全屏查看和导出 SVG。放大后可用滚轮、触控板或触屏滚动画布，也可按住鼠标左键拖动。

在 IDEA 导入本项目并完成索引后，用 **Diagram Source Navigator → Open HTML Diagrams…** 打开此 HTML。带源码映射的节点支持点击或用 Tab 和 Enter 定位到 Java 文件的指定行。Spring AI 依赖需关联 2.0.2 源码。RAG 图如出现同名 `KnowledgeController`，选择第 14 章的候选。 [依赖源码导入说明](../../source-navigation/README.md)

## 1. 总览 · 从 HTTP 请求到模型响应

第 1 章 `POST /chat` 从 `ChatResponse` 提取正文和 Token 用量。第 3 章 `POST /plan` 使用 `entity(StudyPlan.class)` 转换结果，再检查业务约束。ChatClient 将系统指令、用户消息和模型选项合入请求。Advisor 按顺序进入，参与响应处理的 Advisor 按嵌套顺序退出。配置了自动工具调用时，响应返回前会走图 3 的工具循环。模型适配器负责把 Prompt 转成供应商请求；本课程配置的是 OpenAI 兼容接口。下图省略供方请求转换、重试和指标采集细节。[第 1 章源码](../../chapter-01-chat/src/main/java/dev/learning/chapter/LessonController.java) · [第 3 章源码](../../chapter-03-structured/src/main/java/dev/learning/chapter/LessonController.java) · [默认配置](../../course-common/src/main/resources/course-defaults.properties) · [Advisor 参考文档](https://docs.spring.io/spring-ai/reference/api/advisors.html)

```mermaid
flowchart TB
    %% source-map: {"Valid":{"className":"dev.learning.common.Question","line":6},"Bad":{"className":"dev.learning.common.ApiErrors","line":12},"Prompt":{"className":"org.springframework.ai.chat.client.DefaultChatClientUtils","line":50},"Chain":{"className":"org.springframework.ai.chat.client.DefaultChatClient","line":658},"Model":{"className":"org.springframework.ai.openai.OpenAiChatModel","line":230},"Response":{"className":"org.springframework.ai.chat.client.DefaultChatClient","line":659},"Err":{"className":"dev.learning.common.ApiErrors","line":23}}
    %% aligned-layout: {"columns":{"Start":250,"Valid":250,"Bad":65,"Prompt":250,"Mode":250,"Stream":130,"StreamEnd":130,"Chain":370,"Model":370,"Response":370,"Map":370,"Done":205,"Err":535},"edges":[["Start","Valid","bottom","top"],["Valid","Bad","bottom","top"],["Valid","Prompt","bottom","top"],["Prompt","Mode","bottom","top"],["Mode","Stream","bottom","top"],["Stream","StreamEnd","bottom","top"],["Mode","Chain","bottom","top"],["Chain","Model","bottom","top"],["Model","Response","bottom","top"],["Response","Map","bottom","top"],["Map","Done","bottom","top",-30],["Chain","Err","right","top",0,72],["Model","Err","right","top",0,19],["Map","Err","bottom","top",30]]}
    Start(["收到聊天请求"]) --> Valid{"问题参数有效？"}
    Valid -->|否| Bad(["返回 HTTP 400"])
    Valid -->|是| Prompt["ChatClient<br/>组装 Prompt"]
    Prompt --> Mode{"采用哪种调用方式？"}
    Mode -->|stream：订阅执行| Stream[["流式响应 · 图 2"]]
    Stream --> StreamEnd(["SSE 流结束"])
    Mode -->|call：取结果时执行| Chain["进入 Advisor 链<br/>按配置处理请求"]
    Chain --> Model[["ChatModel<br/>请求模型服务"]]
    Model --> Response["响应沿 Advisor 链返回<br/>工具循环见图 3"]
    Response --> Map["提取模型结果"]
    Map --> Done(["返回 HTTP 响应"])
    Chain -->|Advisor 处理异常| Err
    Model -->|模型调用异常| Err(["ApiErrors 返回 HTTP 502"])
    Map -->|转换失败或业务校验失败| Err
    classDef success fill:#dcfce7,stroke:#42815a,color:#173a25
    classDef failure fill:#fee2e2,stroke:#b86a6a,color:#622525
    classDef decision fill:#fff4cc,stroke:#ae9342,color:#443912
    class Valid,Mode decision
    class Done success
    class Bad,Err failure
```

## 2. 流式响应 · SSE 的正常结束、失败与取消

以第 14 章 `GET /stream` 为例，入口接收总览中已校验的问题，使用 `stream().content()` 读取文本片段。订阅时经过 `StreamAdvisor` 链，终端调用 `ChatModel.stream(Prompt)`。每个 `token` 事件是一个文本片段，长度由上游分块决定。正常完成时发出 `done`，上游报错时发出 `failure`，取消时终止订阅。第 4 章还会发出连接状态和首次思考提示，下图采用第 14 章的事件集合。[第 14 章 StreamingController](../../chapter-14-assistant/src/main/java/dev/learning/chapter/StreamingController.java) · [第 4 章流式示例](../../chapter-04-streaming/src/main/java/dev/learning/chapter/LessonController.java)

```mermaid
flowchart TB
    %% source-map: {"Start":{"className":"dev.learning.chapter.StreamingController","line":16},"Flux":{"className":"dev.learning.chapter.StreamingController","line":22},"Stream":{"className":"org.springframework.ai.chat.client.advisor.ChatModelStreamAdvisor","line":53},"Token":{"className":"dev.learning.chapter.StreamingController","line":24},"Done":{"className":"dev.learning.chapter.StreamingController","line":26},"Fail":{"className":"dev.learning.chapter.StreamingController","line":27}}
    %% aligned-layout: {"columns":{"Start":300,"Flux":300,"Subscribe":300,"Stream":300,"Signal":300,"Token":158,"Ending":442,"Fail":252,"Done":442,"Cancel":632},"alignTop":{"Token":"Ending"},"edges":[["Start","Flux","bottom","top"],["Flux","Subscribe","bottom","top"],["Subscribe","Stream","bottom","top"],["Stream","Signal","bottom","top"],["Signal","Token","bottom","top"],["Token","Signal","left","left",0,0,25],["Signal","Ending","bottom","top"],["Ending","Fail","bottom","top"],["Ending","Done","bottom","top"],["Ending","Cancel","bottom","top"]]}
    Start(["收到流式请求"]) --> Flux["组装文本 Flux"]
    Flux --> Subscribe["Web 层订阅 Flux"]
    Subscribe --> Stream["进入流式 Advisor 链<br/>发起模型请求"]
    Stream --> Signal{"收到文本片段？"}
    Signal -->|是| Token["发送 token 事件"]
    Token --> Signal
    Signal -->|否| Ending{"终止原因？"}
    Ending -->|上游报错| Fail(["发送失败事件"])
    Ending -->|正常完成| Done(["发送完成事件"])
    Ending -->|订阅取消| Cancel(["停止事件发送"])
    classDef success fill:#dcfce7,stroke:#42815a,color:#173a25
    classDef failure fill:#fee2e2,stroke:#b86a6a,color:#622525
    classDef decision fill:#fff4cc,stroke:#ae9342,color:#443912
    class Signal,Ending decision
    class Done success
    class Fail failure
```

## 3. 工具调用 · 执行回调并决定是否继续

以第 6 章 `POST /tools/chat` 的同步路径为例。`ChatClient` 注册工具定义，`ToolCallingAdvisor` 控制循环，`ToolCallingManager` 执行应用侧回调。第 11 章通过同一回调接口接入 MCP 工具。图中“直接返回”对应 `returnDirect`，模型调用异常和其他工具执行异常均向上传播。“达到工具上限”指框架收到 `ToolCallLimitExceededException` 时的处理，实际限制取决于工具执行配置。图中省略流式工具响应聚合和具体回调的异常策略。[第 6 章源码](../../chapter-06-tools/src/main/java/dev/learning/chapter/LessonController.java) · [第 11 章源码](../../chapter-11-mcp-client/src/main/java/dev/learning/chapter/McpController.java) · [ToolCallingAdvisor 参考文档](https://docs.spring.io/spring-ai/reference/api/tools/tool-calling-advisor.html)

```mermaid
flowchart TB
    %% source-map: {"Init":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":153},"Round":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":167},"Check":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":174},"Execute":{"className":"org.springframework.ai.model.tool.DefaultToolCallingManager","line":328},"Direct":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":198},"Limit":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":190},"AsResponse":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":205},"History":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":211},"Finish":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":218},"Return":{"className":"org.springframework.ai.chat.client.advisor.ToolCallingAdvisor","line":219}}
    %% aligned-layout: {"columns":{"Start":320,"Init":320,"Round":320,"Check":320,"Execute":320,"Result":320,"Direct":320,"AsResponse":320,"Finish":320,"Return":320,"Limit":100,"Fail":535,"History":550},"rows":{"Start":28,"Init":105,"Round":204,"Check":315,"Execute":424,"Result":533,"Direct":674,"Limit":674,"Fail":674,"AsResponse":785,"History":785,"Finish":882,"Return":964},"decisionHeight":{"Check":0.55,"Result":0.55,"Direct":0.55},"edges":[["Start","Init","bottom","top"],["Init","Round","bottom","top"],["Round","Check","bottom","top"],["Check","Finish","left","left",0,0,-18],["Check","Execute","bottom","top"],["Execute","Result","bottom","top"],["Result","Direct","bottom","top"],["Result","Limit","left","top"],["Limit","Finish","bottom","top",0,-45],["Result","Fail","bottom","top",0,-27],["Direct","AsResponse","bottom","top"],["AsResponse","Finish","bottom","top"],["Direct","History","right","top"],["History","Round","right","right",0,-18,690],["Round","Fail","right","top",0,27],["Finish","Return","bottom","top"]]}
    Start(["开始工具调用流程"]) --> Init["载入 Prompt<br/>初始化上下文"]
    Init --> Round["调用下游模型<br/>发送工具定义"]
    Round --> Check{"有可执行调用？"}
    Check -->|否| Finish["汇总 Token 用量"]
    Check -->|是| Execute["按名称和参数<br/>执行工具回调"]
    Execute --> Result{"执行结果？"}
    Result -->|返回结果| Direct{"直接返回？"}
    Result -->|达到工具上限| Limit["构造上限响应"]
    Limit --> Finish
    Result -->|工具执行异常| Fail(["该请求失败"])
    Direct -->|是| AsResponse["构造工具响应"]
    AsResponse --> Finish
    Direct -->|否| History["将工具请求和结果<br/>加入对话历史"]
    History --> Round
    Round -->|模型调用异常| Fail
    Finish --> Return(["将响应返回上游 Advisor"])
    classDef success fill:#dcfce7,stroke:#42815a,color:#173a25
    classDef failure fill:#fee2e2,stroke:#b86a6a,color:#622525
    classDef decision fill:#fff4cc,stroke:#ae9342,color:#443912
    class Check,Result,Direct decision
    class Return success
    class Fail failure
```

## 4. 会话记忆 · 加入上下文并写回回复

以第 14 章 `POST /conversations/{id}/chat` 为例。Controller 将路径参数作为 `conversationId` 传给 `MessageChatMemoryAdvisor`。窗口裁剪由 `MessageWindowChatMemory` 负责，存储由 `ChatMemoryRepository` 负责。用户消息在模型调用之前写入，因此下游失败时这条消息可能已经留在记忆中。图中省略窗口裁剪的内部规则和清理会话的独立接口。[MemoryController](../../chapter-14-assistant/src/main/java/dev/learning/chapter/MemoryController.java) · [MemoryConfiguration](../../chapter-14-assistant/src/main/java/dev/learning/chapter/MemoryConfiguration.java) · [Chat Memory 参考文档](https://docs.spring.io/spring-ai/reference/api/chat-memory.html)

```mermaid
flowchart TB
    %% source-map: {"Start":{"className":"dev.learning.chapter.MemoryController","line":33},"Load":{"className":"org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor","line":78},"Present":{"className":"org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor","line":83},"Prepend":{"className":"org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor","line":84},"Arrange":{"className":"org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor","line":92},"SaveQuestion":{"className":"org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor","line":104},"SaveAnswer":{"className":"org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor","line":146},"Return":{"className":"org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor","line":147}}
    %% aligned-layout: {"columns":{"Start":300,"Load":300,"Present":300,"Prepend":300,"Arrange":300,"SaveQuestion":300,"Call":300,"Outcome":300,"SaveAnswer":300,"Return":300,"Fail":500},"edges":[["Start","Load","bottom","top"],["Load","Present","bottom","top"],["Present","Prepend","bottom","top"],["Present","Arrange","right","right",0,0,420],["Prepend","Arrange","bottom","top"],["Arrange","SaveQuestion","bottom","top"],["SaveQuestion","Call","bottom","top"],["Call","Outcome","bottom","top"],["Outcome","SaveAnswer","bottom","top"],["Outcome","Fail","right","top",0,-15],["SaveAnswer","Return","bottom","top"],["Load","Fail","right","top",0,45],["SaveQuestion","Fail","right","top",0,15],["SaveAnswer","Fail","right","top",0,-45]]}
    Start(["进入记忆流程"]) --> Load["读取会话历史"]
    Load --> Present{"已有相同历史？"}
    Present -->|否，且历史非空| Prepend["拼接历史消息"]
    Present -->|是，或历史为空| Arrange["系统消息置前"]
    Prepend --> Arrange
    Arrange --> SaveQuestion["保存用户消息"]
    SaveQuestion --> Call[["调用下游 Advisor 链"]]
    Call --> Outcome{"下游调用结果？"}
    Outcome -->|返回响应| SaveAnswer["保存助手回复"]
    Outcome -->|异常向上传播| Fail(["请求处理失败"])
    SaveAnswer --> Return(["返回模型响应"])
    Load -->|读取抛出异常| Fail
    SaveQuestion -->|写入抛出异常| Fail
    SaveAnswer -->|写入抛出异常| Fail
    classDef success fill:#dcfce7,stroke:#42815a,color:#173a25
    classDef failure fill:#fee2e2,stroke:#b86a6a,color:#622525
    classDef decision fill:#fff4cc,stroke:#ae9342,color:#443912
    class Present,Outcome decision
    class Return success
    class Fail failure
```

## 5. RAG 问答 · 向量检索与无命中提前返回

以第 14 章 `POST /knowledge/ask` 为例。前置的 `POST /knowledge/ingest` 通过 `TokenTextSplitter` 切分语料，`PgVectorStore.add` 将片段向量与元数据写入 PostgreSQL。问答时由 Controller 显式检索，阈值为 0.3，最多取 3 个片段。命中时将片段 ID 和正文加入 Prompt，并要求模型引用片段 ID。无命中时来源为空。图中「检索异常」涵盖向量化或检索失败，「生成异常」涵盖模型调用或结果处理失败。图中省略独立的自定义文档导入流程。[KnowledgeController](../../chapter-14-assistant/src/main/java/dev/learning/chapter/KnowledgeController.java) · [PgVectorStore 参考文档](https://docs.spring.io/spring-ai/reference/api/vectordbs/pgvector.html)

```mermaid
flowchart TB
    %% source-map: {"Start":{"className":"dev.learning.chapter.KnowledgeController","line":89},"Search":{"className":"dev.learning.chapter.KnowledgeController","line":92},"Hits":{"className":"dev.learning.chapter.KnowledgeController","line":94},"Empty":{"className":"dev.learning.chapter.KnowledgeController","line":94},"Context":{"className":"dev.learning.chapter.KnowledgeController","line":102},"Model":{"className":"dev.learning.chapter.KnowledgeController","line":115},"Done":{"className":"dev.learning.chapter.KnowledgeController","line":117},"Fail":{"className":"dev.learning.common.ApiErrors","line":23}}
    %% aligned-layout: {"columns":{"Start":260,"Search":260,"Hits":260,"Empty":72,"Context":260,"Model":260,"Done":260,"Fail":465},"rows":{"Start":28,"Search":105,"Hits":208,"Empty":322,"Context":322,"Model":416,"Done":510,"Fail":510},"decisionHeight":{"Hits":0.55},"edges":[["Start","Search","bottom","top"],["Search","Hits","bottom","top"],["Hits","Empty","left","top"],["Hits","Context","bottom","top"],["Context","Model","bottom","top"],["Model","Done","bottom","top"],["Search","Fail","right","top",0,10],["Model","Fail","bottom","top",28,-28]]}
    Start(["收到知识库问题"]) --> Search[["问题向量化<br/>检索最多 3 个片段"]]
    Search --> Hits{"有合格片段？"}
    Hits -->|否| Empty(["资料不足"])
    Hits -->|是| Context["构建 Prompt<br/>加入问题和检索片段"]
    Context --> Model[["同步生成回答"]]
    Model --> Done(["返回回答与检索来源"])
    Search -->|检索异常| Fail(["ApiErrors 返回 HTTP 502"])
    Model -->|生成异常| Fail
    classDef success fill:#dcfce7,stroke:#42815a,color:#173a25
    classDef failure fill:#fee2e2,stroke:#b86a6a,color:#622525
    classDef decision fill:#fff4cc,stroke:#ae9342,color:#443912
    class Hits decision
    class Done,Empty success
    class Fail failure
```
