# Spring AI 核心类关系与源码阅读指南

本文以本仓库使用的 **Spring AI 2.0.2** 为基础，展示核心接口、实现类之间的关系，以及各自的主要职责和核心方法。

配套阅读：[核心调用时序图](../sequence-diagrams/spring-ai-core-sequences.md) · [时序图交互页面](../spring-ai-core-sequences.html)。

## 查看彩色类图

用浏览器打开上一级目录的 [Mermaid.js 类图展示页面](../spring-ai-core-class-relationships.html)，可切换六张类图、缩放、循环切换展示模式、导出带样式的 SVG。页面使用本地 Mermaid.js 12.3.0 运行库，无需联网；分享页面时请同时保留 `class-diagrams/` 模块目录。

展示模式按 **默认视图 → 浏览器全屏 → 屏幕全屏 → 默认视图** 循环。浏览器全屏指铺满当前浏览器内容区域，屏幕全屏使用浏览器原生 Fullscreen API 占满屏幕。工具栏和全屏右下角均提供切换按钮，按钮文字表示下一种模式；按 `Esc` 可直接回到默认视图。屏幕全屏不可用时跳过该模式返回默认视图。

两种全屏模式均显示类图画布、左上角紧凑导航和右下角缩放/模式切换条；退出后保留各区域原来的收起/展开状态。切换时自动适应画布，同时按可用宽度和高度完整展示整张类图，并为悬浮控件预留空间。

类图导航提供上一张/下一张箭头，也支持键盘 `←` / `→` 循环切换六张图，移动标签焦点时保持页面当前滚动位置。全屏时导航缩小固定在左上角，退出后恢复原位；窄屏下可横向滚动标签。

普通视图画布向下填满窗口剩余高度，并随窗口、工具栏和导航尺寸变化自动调整。导航上下间距已缩小，工具栏上下内边距为 4px，标题及按钮字号同步缩小。两组图例并排移至页面标题区域右上角并顶部对齐，默认收起，按需以浮层展开，不影响现有布局；点击外部或 Esc 关闭；全屏时隐藏图例面板。工具栏保留收起/展开箭头；切换类图后保留折叠状态。页面不再显示底部源码与图形说明区域，源码和详细说明见本文。

普通模式与全屏模式下，在类图画布区域内均支持 **`Shift` + 鼠标滚轮** 缩放：向上放大、向下缩小，范围为 10%–300%，并尽量保持鼠标指向的图形位置不变。未按 `Shift` 时保持普通滚动，图外区域的滚动行为不变；工具栏与全屏悬浮条同步显示当前缩放比例。

展示页面直接使用本文的六段 Mermaid 源码，保留类、方法、职责注释和关系线。固定配色为：接口浅蓝色 `#E7F2FF`、具体类紫色 `#DCD0F3`、抽象类浅橙色 `#FFF0DD`、职责注释淡黄色 `#FFF5AD`、关系连线深色 `#333333`。类型颜色通过 Mermaid 原生 `style` 指令定义，Markdown 渲染和 SVG 导出均保留配色；接口和抽象类同时保留文字标记。

展示页面还按方法的主要用途区分文字颜色，SVG 导出保留这些颜色。方法采用更鲜明的紫、琥珀、红、蓝、绿五色及加粗字重，图例同步使用彩色标签。方法配色由页面在 Mermaid 渲染后应用，普通 Markdown 查看器中的方法文字使用默认颜色。

| 方法用途 | 文字颜色 | 示例 |
|---|---|---|
| 创建 / 构建 | 紫色 `#7C1CC4` | `builder()`、`mutate()`、`prompt()` |
| 配置 / 增强 | 琥珀色 `#946000` | `user()`、`options()`、`before()`、`after()` |
| 执行 / 调用 | 红色 `#C21E32` | `call()`、`stream()`、`executeToolCalls()` |
| 读取 / 查询 | 蓝色 `#0057D9` | `getResult()`、`findByConversationId()`、`similaritySearch()` |
| 写入 / 清理 | 绿色 `#08753B` | `add()`、`saveAll()`、`delete()`、`clear()` |

方法颜色表示用途，不表示 Java 的 `static`、`abstract` 等修饰符。`content()`、`chatResponse()`、`entity()` 按执行入口归类。

展示页面按 Mermaid 的现有层级将同层类框顶部水平对齐，职责注释随所属类框移动，连线端点同步调整，并使主线段横平竖直，转弯处采用小圆角过渡，避免生硬的 90° 折角；不改变类、成员或关系含义。SVG 导出保留对齐后的布局。

为保持可读性，图中省略部分泛型、重载方法及辅助接口；列出的方法包含继承方法。关系图用于理解核心结构，不是完整 UML 或全部成员清单。`ChatClientRequestSpec` 等嵌套类型使用短名称。

## 本地源码跳转

通过 [Diagram Source Navigator 插件](https://github.com/iibobo/diagram-source-navigator) 的 **Tools → Open Class Diagram with Source Navigation…** 打开本页 HTML，然后点击类名或方法名。插件使用类全限定名及精确方法签名查找 IDEA 项目与第三方 JAR 中的声明；有 sources JAR 时打开源码，否则使用 IDEA 反编译视图。直接用 `file://` 打开不建立插件连接。

映射见 [`spring-ai-source-map.json`](spring-ai-source-map.json)，不依赖源码副本或机器上的绝对路径。嵌套类型使用完整外部类路径，继承方法标明实际声明类，重载方法使用擦除泛型后的完整参数类型。

在 IDEA Maven 面板启用可选 `source-navigation` profile 并重新导入，可索引 Ollama、Anthropic 等图中依赖；详见 [导航模块](../../source-navigation/README.md)。工具栏“检查全部跳转”会实际打开六张图的每个入口，完成后下载 JSON 报告。当前验收状态见 [检查报告](source-navigation-audit.md)。

## 关系线图例

| 图形 | 含义 |
|---|---|
| `父类 <\|-- 子类` | 类继承；也用于接口继承 |
| `接口 <\|.. 实现类` | 实现接口 |
| `调用者 ..> 被调用者` | 使用、调用或创建 |
| `持有者 --> 对象` | 持有、关联 |
| `整体 o-- 部分` | 包含关系 |

**空心三角箭头始终指向父类型或接口。** 所有继承线与实现线均直接标注“继承”或“实现”；其他关系线标注具体的调用、关联或包含含义。关系线宽度设为 Mermaid 初始默认值的 2 倍（2px），箭头、菱形和虚线间隔保留默认样式，SVG 导出保持一致。 Spring AI 包含多组相互协作的抽象，整体呈现为关系网。图表使用 Mermaid，需在支持 Mermaid 的 Markdown 查看器中打开。

## 1. 核心调用：ChatClient → Advisor → ChatModel

```mermaid
classDiagram
    direction TB

    class ChatClient {
        <<interface>>
        +builder(ChatModel)
        +prompt()
        +prompt(String)
        +prompt(Prompt)
        +mutate()
    }

    class DefaultChatClient {
        +prompt()
        +mutate()
    }

    class ChatClientRequestSpec {
        <<interface>>
        +system(String)
        +user(String)
        +options(...)
        +advisors(...)
        +tools(...)
        +call()
        +stream()
    }

    class CallResponseSpec {
        <<interface>>
        +content()
        +chatResponse()
        +entity(Class)
    }

    class StreamResponseSpec {
        <<interface>>
        +content()
        +chatResponse()
    }

    class Model {
        <<interface>>
        +call(request)
    }

    class StreamingModel {
        <<interface>>
        +stream(request)
    }

    class StreamingChatModel {
        <<interface>>
        +stream(Prompt)
    }

    class ChatModel {
        <<interface>>
        +call(Prompt)
        +stream(Prompt)
        +getOptions()
    }

    class OpenAiChatModel {
        +call(Prompt)
        +stream(Prompt)
    }

    class OllamaChatModel {
        +call(Prompt)
        +stream(Prompt)
    }

    class AnthropicChatModel {
        +call(Prompt)
        +stream(Prompt)
    }

    ChatClient <|.. DefaultChatClient : 实现
    ChatClient ..> ChatClientRequestSpec : prompt 返回
    ChatClientRequestSpec ..> CallResponseSpec : call 返回
    ChatClientRequestSpec ..> StreamResponseSpec : stream 返回

    Model <|-- ChatModel : 继承
    StreamingModel <|-- StreamingChatModel : 继承
    StreamingChatModel <|-- ChatModel : 继承

    ChatModel <|.. OpenAiChatModel : 实现
    ChatModel <|.. OllamaChatModel : 实现
    ChatModel <|.. AnthropicChatModel : 实现
    StreamingChatModel <|.. AnthropicChatModel : 实现

    DefaultChatClient --> ChatModel : 通过 Advisor 链调用

    note for ChatClient "应用入口：提供易用的流式 API"
    note for ChatClientRequestSpec "单次请求配置：消息、选项、工具与 Advisor"
    note for ChatModel "模型契约：Prompt 输入，ChatResponse 输出"
    note for OpenAiChatModel "供应商适配：请求转换、SDK 调用、响应转换"

%% 按类型配色：接口浅蓝、具体类紫色、抽象类浅橙
    style ChatClient fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style DefaultChatClient fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ChatClientRequestSpec fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style CallResponseSpec fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style StreamResponseSpec fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style Model fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style StreamingModel fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style StreamingChatModel fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style ChatModel fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style OpenAiChatModel fill:#DCD0F3,stroke:#8055BA,color:#292735
    style OllamaChatModel fill:#DCD0F3,stroke:#8055BA,color:#292735
    style AnthropicChatModel fill:#DCD0F3,stroke:#8055BA,color:#292735
```

- `ChatClient` 没有继承 `ChatModel`，它在更高层组织和增强调用。
- `ChatClientRequestSpec`、`CallResponseSpec`、`StreamResponseSpec` 是 `ChatClient` 的嵌套接口。
- `content()`、`chatResponse()`、`entity(...)` 分别对应文本、完整响应、Java 对象等结果读取方式。
- 图中的“流式 API”指链式配置风格；持续返回响应片段由 `stream()` 表示。

本仓库入口：[`AiConfiguration.java`](../../course-common/src/main/java/dev/learning/common/AiConfiguration.java)、[`第 1 章 LessonController.java`](../../chapter-01-chat/src/main/java/dev/learning/chapter/LessonController.java)。

参考：[ChatClient API](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/client/ChatClient.html)、[ChatModel API](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/model/ChatModel.html)、[2.0.2 DefaultChatClient 源码](https://github.com/spring-projects/spring-ai/blob/v2.0.2/spring-ai-client-chat/src/main/java/org/springframework/ai/chat/client/DefaultChatClient.java)。

## 2. 数据结构：模型接收什么、返回什么

```mermaid
classDiagram
    direction TB

    class Prompt {
        +getInstructions()
        +getOptions()
    }

    class ChatOptions {
        <<interface>>
        +getModel()
        +getTemperature()
    }

    class Message {
        <<interface>>
        +getMessageType()
        +getText()
        +getMetadata()
    }

    class AbstractMessage {
        <<abstract>>
        +getMessageType()
        +getText()
        +getMetadata()
    }

    class SystemMessage
    class UserMessage
    class AssistantMessage {
        +getToolCalls()
        +hasToolCalls()
    }
    class ToolResponseMessage {
        +getResponses()
    }

    class ChatResponse {
        +getResult()
        +getResults()
        +getMetadata()
        +hasToolCalls()
    }

    class Generation {
        +getOutput()
        +getMetadata()
    }

    Prompt o-- Message : 包含多条消息
    Prompt --> ChatOptions : 模型选项

    Message <|.. AbstractMessage : 实现
    AbstractMessage <|-- SystemMessage : 继承
    AbstractMessage <|-- UserMessage : 继承
    AbstractMessage <|-- AssistantMessage : 继承
    AbstractMessage <|-- ToolResponseMessage : 继承

    ChatResponse o-- Generation : 包含一个或多个生成结果
    Generation --> AssistantMessage : 模型输出

    note for Prompt "输入容器：消息列表与调用选项"
    note for SystemMessage "系统规则、角色与约束"
    note for UserMessage "用户输入，可包含多模态内容"
    note for AssistantMessage "模型生成的内容及工具调用请求"
    note for ToolResponseMessage "应用执行工具后返回的结果"
    note for ChatResponse "完整响应：生成结果与 usage 等元数据"

%% 按类型配色：接口浅蓝、具体类紫色、抽象类浅橙
    style Prompt fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ChatOptions fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style Message fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style AbstractMessage fill:#FFF0DD,stroke:#B67526,color:#694011
    style SystemMessage fill:#DCD0F3,stroke:#8055BA,color:#292735
    style UserMessage fill:#DCD0F3,stroke:#8055BA,color:#292735
    style AssistantMessage fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ToolResponseMessage fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ChatResponse fill:#DCD0F3,stroke:#8055BA,color:#292735
    style Generation fill:#DCD0F3,stroke:#8055BA,color:#292735
```

第 1 章中的结果读取：

```java
response.getResult().getOutput().getText();
```

对应数据路径：

```text
ChatResponse → Generation → AssistantMessage → 文本
```

**`AssistantMessage` 也可能携带工具调用请求，因此不能把模型响应都理解为最终答案。**

参考：[模型与消息结构](https://docs.spring.io/spring-ai/reference/api/chatmodel.html)、[AbstractMessage](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/messages/AbstractMessage.html)、[Generation](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/model/Generation.html)。

## 3. Advisor：主线上的扩展与控制机制

```mermaid
classDiagram
    direction TB

    class Advisor {
        <<interface>>
        +getName()
        +getOrder()
    }

    class CallAdvisor {
        <<interface>>
        +adviseCall(request, chain)
    }

    class StreamAdvisor {
        <<interface>>
        +adviseStream(request, chain)
    }

    class BaseAdvisor {
        <<interface>>
        +before(request, chain)
        +after(response, chain)
    }

    class BaseChatMemoryAdvisor {
        <<interface>>
        +getConversationId(context)
    }

    class MessageChatMemoryAdvisor {
        +before(request, chain)
        +after(response, chain)
    }

    class QuestionAnswerAdvisor {
        +before(request, chain)
        +after(response, chain)
    }

    class ToolCallingAdvisor {
        +adviseCall(request, chain)
        +adviseStream(request, chain)
    }

    class ChatModelCallAdvisor {
        +adviseCall(request, chain)
    }

    class ChatModelStreamAdvisor {
        +adviseStream(request, chain)
    }

    class CallAdvisorChain {
        <<interface>>
        +nextCall(request)
    }

    class StreamAdvisorChain {
        <<interface>>
        +nextStream(request)
    }

    class ChatModel {
        <<interface>>
    }

    Advisor <|-- CallAdvisor : 继承
    Advisor <|-- StreamAdvisor : 继承

    CallAdvisor <|-- BaseAdvisor : 继承
    StreamAdvisor <|-- BaseAdvisor : 继承
    BaseAdvisor <|-- BaseChatMemoryAdvisor : 继承

    BaseChatMemoryAdvisor <|.. MessageChatMemoryAdvisor : 实现
    BaseAdvisor <|.. QuestionAnswerAdvisor : 实现

    CallAdvisor <|.. ToolCallingAdvisor : 实现
    StreamAdvisor <|.. ToolCallingAdvisor : 实现

    CallAdvisor <|.. ChatModelCallAdvisor : 实现
    StreamAdvisor <|.. ChatModelStreamAdvisor : 实现

    CallAdvisor ..> CallAdvisorChain : 继续同步链
    StreamAdvisor ..> StreamAdvisorChain : 继续流式链

    ChatModelCallAdvisor ..> ChatModel : call
    ChatModelStreamAdvisor ..> ChatModel : stream

    note for BaseAdvisor "封装常见的 before → 下游调用 → after 模板"
    note for MessageChatMemoryAdvisor "读取历史消息，更新会话记忆"
    note for QuestionAnswerAdvisor "检索知识，增强模型上下文"
    note for ToolCallingAdvisor "控制模型与工具之间的执行循环"
    note for ChatModelCallAdvisor "同步链末端：调用模型"

%% 按类型配色：接口浅蓝、具体类紫色、抽象类浅橙
    style Advisor fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style CallAdvisor fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style StreamAdvisor fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style BaseAdvisor fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style BaseChatMemoryAdvisor fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style MessageChatMemoryAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style QuestionAnswerAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ToolCallingAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ChatModelCallAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ChatModelStreamAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style CallAdvisorChain fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style StreamAdvisorChain fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style ChatModel fill:#E7F2FF,stroke:#3D78A8,color:#173A58
```

图中省略了 `MemoryAdvisor`、`ToolAdvisor` 等附加接口。`BaseAdvisor` 自身是接口，通过默认方法复用调用模板。

阅读这部分源码时，重点回答三个问题：

```text
adviseCall(...)
    ├─ 如何修改 request？
    ├─ 在哪里调用 chain.nextCall(...)？
    └─ 如何处理 response？
```

`getOrder()` 决定链顺序，数值较小的先进入。Advisor 可以继续调用下游，也可以直接返回响应。

参考：[Advisor 机制](https://docs.spring.io/spring-ai/reference/api/advisors.html)、[BaseAdvisor](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/client/advisor/api/BaseAdvisor.html)、[BaseChatMemoryAdvisor](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/client/advisor/api/BaseChatMemoryAdvisor.html)。

## 4. 会话记忆：流程、策略、存储三层分离

```mermaid
classDiagram
    direction TB

    class MessageChatMemoryAdvisor {
        +before(request, chain)
        +after(response, chain)
    }

    class ChatMemory {
        <<interface>>
        +add(conversationId, messages)
        +get(conversationId)
        +clear(conversationId)
    }

    class MessageWindowChatMemory {
        +add(conversationId, messages)
        +get(conversationId)
        +clear(conversationId)
    }

    class ChatMemoryRepository {
        <<interface>>
        +findConversationIds()
        +findByConversationId(id)
        +saveAll(id, messages)
        +deleteByConversationId(id)
    }

    class InMemoryChatMemoryRepository
    class JdbcChatMemoryRepository

    MessageChatMemoryAdvisor --> ChatMemory : 调用记忆能力
    ChatMemory <|.. MessageWindowChatMemory : 实现
    MessageWindowChatMemory --> ChatMemoryRepository : 委托存取

    ChatMemoryRepository <|.. InMemoryChatMemoryRepository : 实现
    ChatMemoryRepository <|.. JdbcChatMemoryRepository : 实现

    note for MessageChatMemoryAdvisor "流程层：把记忆接入模型调用"
    note for MessageWindowChatMemory "策略层：保留消息窗口并裁剪上下文"
    note for ChatMemoryRepository "存储层：按会话 ID 保存与读取消息"
    note for InMemoryChatMemoryRepository "进程内保存"
    note for JdbcChatMemoryRepository "通过 JDBC 保存"

%% 按类型配色：接口浅蓝、具体类紫色、抽象类浅橙
    style MessageChatMemoryAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ChatMemory fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style MessageWindowChatMemory fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ChatMemoryRepository fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style InMemoryChatMemoryRepository fill:#DCD0F3,stroke:#8055BA,color:#292735
    style JdbcChatMemoryRepository fill:#DCD0F3,stroke:#8055BA,color:#292735
```

对应本仓库：

- 第 5 章：消息窗口与内存存储，参见 [`MemoryConfiguration.java`](../../chapter-05-memory/src/main/java/dev/learning/chapter/MemoryConfiguration.java) 和 [`MemoryController.java`](../../chapter-05-memory/src/main/java/dev/learning/chapter/MemoryController.java)。
- 第 8 章：消息窗口与 JDBC 存储，参见 [`MemoryConfiguration.java`](../../chapter-08-persistence/src/main/java/dev/learning/chapter/MemoryConfiguration.java)。

**`ChatMemory` 与 `ChatMemoryRepository` 是委托关系，没有继承关系。** 前者决定保留什么，后者负责保存和读取。`saveAll(...)` 的语义是替换指定会话当前保存的全部消息。

参考：[ChatMemory](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/memory/ChatMemory.html)、[ChatMemoryRepository](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/chat/memory/ChatMemoryRepository.html)。

## 5. 工具调用：循环、分派、执行的职责划分

```mermaid
classDiagram
    direction TB

    class ToolCallingAdvisor {
        +adviseCall(request, chain)
        +adviseStream(request, chain)
    }

    class ToolCallingManager {
        <<interface>>
        +resolveToolDefinitions(options)
        +executeToolCalls(prompt, response)
    }

    class DefaultToolCallingManager {
        +resolveToolDefinitions(options)
        +executeToolCalls(prompt, response)
    }

    class ToolCallback {
        <<interface>>
        +getToolDefinition()
        +getToolMetadata()
        +call(toolInput)
        +call(toolInput, toolContext)
    }

    class MethodToolCallback {
        +call(toolInput, toolContext)
    }

    class FunctionToolCallback {
        +call(toolInput, toolContext)
    }

    class SyncMcpToolCallback {
        +call(toolInput, toolContext)
    }

    class ToolDefinition {
        <<interface>>
        +name()
        +description()
        +inputSchema()
    }

    ToolCallingAdvisor --> ToolCallingManager : 委托工具执行
    ToolCallingManager <|.. DefaultToolCallingManager : 实现

    DefaultToolCallingManager ..> ToolCallback : 查找并调用
    ToolCallback --> ToolDefinition : 暴露定义

    ToolCallback <|.. MethodToolCallback : 实现
    ToolCallback <|.. FunctionToolCallback : 实现
    ToolCallback <|.. SyncMcpToolCallback : 实现

    note for ToolCallingAdvisor "循环控制：模型 → 工具 → 模型"
    note for DefaultToolCallingManager "执行分派：定位回调并汇总执行结果"
    note for MethodToolCallback "适配 Java 方法，常用于 @Tool 方法"
    note for FunctionToolCallback "适配 Java 函数"
    note for SyncMcpToolCallback "适配远端 MCP 工具"
    note for ToolDefinition "提供给模型的工具名称、说明和参数结构"

%% 按类型配色：接口浅蓝、具体类紫色、抽象类浅橙
    style ToolCallingAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ToolCallingManager fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style DefaultToolCallingManager fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ToolCallback fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style MethodToolCallback fill:#DCD0F3,stroke:#8055BA,color:#292735
    style FunctionToolCallback fill:#DCD0F3,stroke:#8055BA,color:#292735
    style SyncMcpToolCallback fill:#DCD0F3,stroke:#8055BA,color:#292735
    style ToolDefinition fill:#E7F2FF,stroke:#3D78A8,color:#173A58
```

主要分工：

```text
模型：提出调用哪个工具、传什么参数
Advisor：控制是否继续循环
Manager：分派执行
Callback：适配实际工具
```

在 **2.0.2** 中，框架提供的工具循环位于 `ToolCallingAdvisor`；直接调用 `ChatModel` 不会自动执行工具请求。阅读 1.x 教程时，需要注意工具循环位置的变化。

本仓库入口：[`第 6 章 LessonController.java`](../../chapter-06-tools/src/main/java/dev/learning/chapter/LessonController.java)、[`LearningTools.java`](../../course-common/src/main/java/dev/learning/common/LearningTools.java)。第 13 章手写的有限步 Agent 决策循环属于应用层编排，与这里的框架工具调用循环分别阅读。

参考：[工具调用流程](https://docs.spring.io/spring-ai/reference/api/tools.html)、[ToolCallingManager](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/model/tool/ToolCallingManager.html)、[ToolCallback](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/tool/ToolCallback.html)。

## 6. RAG 与向量存储：检索能力如何接回主线

```mermaid
classDiagram
    direction TB

    class QuestionAnswerAdvisor {
        +before(request, chain)
        +after(response, chain)
    }

    class DocumentWriter {
        <<interface>>
        +accept(documents)
    }

    class VectorStoreRetriever {
        <<interface>>
        +similaritySearch(request)
    }

    class VectorStore {
        <<interface>>
        +add(documents)
        +delete(ids)
        +delete(filterExpression)
        +similaritySearch(request)
    }

    class AbstractObservationVectorStore {
        <<abstract>>
        +add(documents)
        +similaritySearch(request)
    }

    class PgVectorStore {
        +doAdd(documents)
        +doSimilaritySearch(request)
    }

    class EmbeddingModel {
        <<interface>>
        +call(EmbeddingRequest)
        +embed(String)
        +embed(List)
        +dimensions()
    }

    class SearchRequest {
        +builder()
        +getQuery()
        +getTopK()
        +getSimilarityThreshold()
        +getFilterExpression()
    }

    class Document {
        +getId()
        +getText()
        +getMetadata()
    }

    DocumentWriter <|-- VectorStore : 继承
    VectorStoreRetriever <|-- VectorStore : 继承

    VectorStore <|.. AbstractObservationVectorStore : 实现
    AbstractObservationVectorStore <|-- PgVectorStore : 继承

    QuestionAnswerAdvisor --> VectorStore : 检索上下文
    VectorStore ..> SearchRequest : 检索参数
    VectorStore ..> Document : 写入与返回
    AbstractObservationVectorStore --> EmbeddingModel : 持有向量模型
    PgVectorStore ..> EmbeddingModel : 文档及查询向量化

    note for QuestionAnswerAdvisor "把检索到的资料加入模型请求"
    note for VectorStore "统一文档写入、删除和相似度检索契约"
    note for AbstractObservationVectorStore "封装公共观测逻辑，委托具体存储操作"
    note for PgVectorStore "使用 PostgreSQL 与 pgvector 存储和检索"
    note for EmbeddingModel "把文本转换为向量"
    note for Document "文档片段：内容、标识与元数据"

%% 按类型配色：接口浅蓝、具体类紫色、抽象类浅橙
    style QuestionAnswerAdvisor fill:#DCD0F3,stroke:#8055BA,color:#292735
    style DocumentWriter fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style VectorStoreRetriever fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style VectorStore fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style AbstractObservationVectorStore fill:#FFF0DD,stroke:#B67526,color:#694011
    style PgVectorStore fill:#DCD0F3,stroke:#8055BA,color:#292735
    style EmbeddingModel fill:#E7F2FF,stroke:#3D78A8,color:#173A58
    style SearchRequest fill:#DCD0F3,stroke:#8055BA,color:#292735
    style Document fill:#DCD0F3,stroke:#8055BA,color:#292735
```

本仓库第 7 章在 [`KnowledgeController.java`](../../chapter-07-rag/src/main/java/dev/learning/chapter/KnowledgeController.java) 中显式执行检索和上下文拼接，便于看清流程；图中的 `QuestionAnswerAdvisor` 展示如何把这段过程封装成可复用扩展。

```text
入库：Document → 切块 → VectorStore.add → 向量化与存储
问答：问题 → similaritySearch → 拼接资料 → ChatClient → 回答
```

参考：[VectorStore](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/vectorstore/VectorStore.html)、[PgVectorStore](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/vectorstore/pgvector/PgVectorStore.html)、[EmbeddingModel](https://docs.spring.io/spring-ai/docs/current/api/org/springframework/ai/embedding/EmbeddingModel.html)。

## 继承与实现关系核对（2.0.2）

核对日期：2026-11-20。逐条检查图中的继承线和实现线，对照本地 Maven 缓存的 Spring AI **2.0.2 sources JAR**；未安装的 Ollama、Anthropic 模型源码使用官方仓库 `v2.0.2` 标签核对。

原图 34 条继承/实现关系均与对应类型的直接 `extends` / `implements` 声明一致，没有发现线型或箭头方向错误。另补充 `AnthropicChatModel` 显式实现 `StreamingChatModel` 的关系，更新后共 35 条。

| 图 | 已核对的继承/实现线数 | 重点结论 |
|---|---:|---|
| 核心调用 | 8 | `ChatClient` 与 `ChatModel` 相互独立；`ChatModel` 继承模型及流式接口；Anthropic 显式实现两个聊天模型接口 |
| 数据结构 | 5 | `AbstractMessage` 实现 `Message`，四种消息直接继承 `AbstractMessage` |
| Advisor | 11 | `BaseAdvisor` 是接口；`BaseChatMemoryAdvisor` 继承它；记忆、RAG 与工具 Advisor 的实现线正确 |
| 会话记忆 | 3 | `MessageWindowChatMemory` 实现 `ChatMemory`；两种 Repository 实现 `ChatMemoryRepository` |
| 工具调用 | 4 | Manager 和三个 Callback 的实现关系正确 |
| 向量存储 | 4 | `VectorStore` 继承写入和检索接口；抽象观测类实现它；`PgVectorStore` 继承该抽象类 |

图中保留了核心关系，未画出所有辅助接口。例如：`Advisor extends Ordered`、`BaseChatMemoryAdvisor extends MemoryAdvisor`、`ToolCallingAdvisor implements ToolAdvisor`、`PgVectorStore implements InitializingBean`。这些是有意简化，不表示类型仅有图中列出的父类型。`ChatMemory` 与 Repository、Advisor 与 Manager 之间的连线表示协作关系，不是继承。

核对依据：[OllamaChatModel v2.0.2](https://github.com/spring-projects/spring-ai/blob/v2.0.2/models/spring-ai-ollama/src/main/java/org/springframework/ai/ollama/OllamaChatModel.java)、[AnthropicChatModel v2.0.2](https://github.com/spring-projects/spring-ai/blob/v2.0.2/models/spring-ai-anthropic/src/main/java/org/springframework/ai/anthropic/AnthropicChatModel.java)。其余类型使用 `spring-ai-model`、`spring-ai-client-chat`、`spring-ai-openai`、`spring-ai-vector-store`、`spring-ai-vector-store-advisor`、`spring-ai-pgvector-store`、`spring-ai-model-chat-memory-repository-jdbc`、`spring-ai-mcp` 的同版本源码包。

## 源码阅读顺序

先沿 **`ChatClient → Advisor → ChatModel`** 走通一次请求，再分别沿图中的 **Memory、Tool、VectorStore** 委托箭头深入。

1. 从第 1 章 Controller 进入，观察请求构造与结果提取。
2. 理解 `Prompt`、`Message`、`ChatResponse`、`Generation` 四组数据结构。
3. 跟踪 `DefaultChatClient` 和 Advisor 链，找到末端模型调用。
4. 选择实际使用的一个 `ChatModel` 实现，观察协议转换与响应转换。
5. 每次只增加一种扩展：记忆、RAG、工具调用，比较请求与响应发生了什么变化。
6. 当遇到“这个实现从哪里来”，再回查 Starter、自动配置与 Bean 装配。

每层只需先回答：**输入是什么、做了什么转换、交给谁继续、返回值如何处理。**

以上在线文档的 `current` 路径可能随版本升级变化；核对实现时以项目依赖版本及对应源码标签为准。
