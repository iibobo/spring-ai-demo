# 第09章：监控与效果评估

## 学习目标

完成本章后，能解释并运行「监控与效果评估」，并完成一个小步改造。

## 准备与启动

只需 Java 17+、Maven 3.6.3+ 和智谱通用 API。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-09-observability
```

本章监听 `http://localhost:8109`。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/LessonController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

Actuator 展示健康和 Micrometer 指标，AI 调用返回 usage。指标用于观察调用耗时与用量，固定评估问题用于发现答案回归，两者职责不同。重试上限为2，超时60秒。

## 运行与观察

```bash
curl -sS http://localhost:8109/chat \
  -H 'Content-Type: application/json' \
  -d '{"question": "一句话解释Embedding"}'
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

/actuator/health 正常；完成调用后查看 metrics；运行评估脚本产出逐题结果，人工核对语义。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

为回答长度增加自定义指标。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第09章](../exercises/answers/09.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。
