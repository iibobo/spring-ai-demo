# 第05章：会话记忆

## 学习目标

完成本章后，能解释并运行「会话记忆」，并完成一个小步改造。

## 准备与启动

只需 Java 17+、Maven 3.6.3+ 和智谱通用 API。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-05-memory
```

本章监听 `http://localhost:8105`。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/MemoryController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

SessionAdvisors 从会话事件读取上下文。EventFilter.lastN(12) 选择最近的窗口，边界可向前扩展以保留完整轮次。此章使用内存仓库，进程重启后会话清空。DELETE 通过 SessionService 删除会话。示例仅供本机单人学习，会话 ID 用于选取会话。

## 运行与观察

```bash
curl -sS http://localhost:8105/conversations/demo/chat \
  -H 'Content-Type: application/json' \
  -d '{"question": "记住我叫小林，我正在学习Java"}'
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

同一会话追问名字可得到小林；另一个会话没有该上下文；DELETE 后清空。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

增加获取上下文消息数量的接口。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第05章](../exercises/answers/05.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。
