# 第11章：MCP Client

## 学习目标

完成本章后，能解释并运行「MCP Client」，并完成一个小步改造。

## 准备与启动

先在另一个终端运行 `./scripts/run.sh chapter-10-mcp-server`。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-11-mcp-client
```

本章监听 `http://localhost:8111`。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/McpController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

Client 启动时连接第10章 Server，将远程工具转换为 ToolCallback。与第6章相比，模型入口类似，但工具执行经过 MCP 传输。启动前 Server 必须已就绪。

## 运行与观察

```bash
curl http://localhost:8111/mcp/tools
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

GET /mcp/tools 返回工具名；POST /mcp/chat 可依据远程服务的数据回答；Server 断开时返回错误。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

新增第二个 MCP Server 连接配置。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第11章](../exercises/answers/11.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。
