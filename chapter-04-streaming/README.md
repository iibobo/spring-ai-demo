# 第04章：SSE 流式响应

## 学习目标

完成本章后，能解释并运行「SSE 流式响应」，并完成一个小步改造。

## 准备与启动

只需 Java 17+、Maven 3.6.3+ 和智谱通用 API。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-04-streaming
```

本章监听 `http://localhost:8104`。浏览器打开这个地址体验页面。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/LessonController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

stream().chatResponse() 返回 Flux；MVC 可将 Flux 编码为 SSE，无须把所有 Controller 改成 WebFlux。status、token、done、failure 分别表示连接/思考进度、正文片段、完成和失败。

推理模型可能先输出 reasoningContent，再输出正文。仅使用 stream().content() 会忽略思考阶段；本章使用 chatResponse() 识别这一阶段，只发送状态提示，不展示思考原文。模型调用总超时为 180 秒，MVC 异步超时为 190 秒。状态提示不会缩短模型实际生成耗时。

## 运行与观察

```bash
curl -N 'http://localhost:8104/stream?question=解释SpringAI'
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

curl -N 逐段收到 token，最后收到 done；关闭页面可取消订阅。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

增加停止生成按钮。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第04章](../exercises/answers/04.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。

## 流式回归验证

构建后运行 `python3 scripts/check_streaming.py`（在仓库根目录）。脚本使用本地模拟 OpenAI SSE 服务和真实应用，验证先思考后正文时及时显示进度、正文在结束前到达、最后收到 done，不调用付费模型。
