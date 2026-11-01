# 第12章：截图理解

## 学习目标

完成本章后，能解释并运行「截图理解」，并完成一个小步改造。

## 准备与启动

设置账户可用的 `ZHIPU_VISION_MODEL`，默认 glm-4.6v。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-12-vision
```

本章监听 `http://localhost:8112`。浏览器打开这个地址体验页面。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/LessonController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

图片作为 media 传入 UserMessage，视觉模型与聊天模型分开配置。仅接收 PNG/JPEG、最大5MB。文字识别可能有误，应对照原图核查。

## 运行与观察

```bash
curl -F 'image=@/绝对路径/error.png' http://localhost:8112/vision
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

上传有效截图得到解释；文本文件返回400；超过5MB被上传层拒绝。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

让用户指定分析重点。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第12章](../exercises/answers/12.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。
