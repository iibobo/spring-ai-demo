# 第10章：MCP Server

## 学习目标

完成本章后，能解释并运行「MCP Server」，并完成一个小步改造。

## 准备与启动

本章不需要模型密钥或数据库。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-10-mcp-server
```

本章监听 `http://localhost:8110`。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/ToolConfiguration.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

Server 将课程查询、进度查询发布为 MCP 工具。使用 Streamable HTTP；只绑定127.0.0.1，不需模型密钥。由下一章 Client 完成初始化、发现和执行。

## 运行与观察

```bash
# 用第11章 MCP Client 验证本章 Server
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

启动本章后启动第11章；Client 可发现 course 和 progress 并完成调用。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

增加术语解释工具。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第10章](../exercises/answers/10.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。
