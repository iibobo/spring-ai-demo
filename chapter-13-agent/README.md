# 第13章：工作流与 Agent

## 学习目标

完成本章后，能解释并运行「工作流与 Agent」，并完成一个小步改造。

## 准备与启动

只需 Java 17+、Maven 3.6.3+ 和智谱通用 API。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-13-agent
```

本章监听 `http://localhost:8113`。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/AgentController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

/workflow 固定执行检索、草稿和审阅；/agent 每轮生成结构化 Decision，由 Java 白名单执行。每次请求最多4次决策，trace 记录动作及观察结果，不记录模型隐藏推理。

## 运行与观察

```bash
curl -sS http://localhost:8113/agent \
  -H 'Content-Type: application/json' \
  -d '{"question": "查询rag课程，为demo生成下一步学习建议，标明资料来源"}'
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

返回 trace；非法动作不会被执行；连续不结束时 exhausted=true，最多4步。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

阻止重复执行完全相同的动作。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第13章](../exercises/answers/13.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。
