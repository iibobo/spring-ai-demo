# 第08章：JDBC 持久化记忆

## 学习目标

完成本章后，能解释并运行「JDBC 持久化记忆」，并完成一个小步改造。

## 准备与启动

先从仓库根目录启动数据库：`docker compose up -d --wait`。数据库用于保存会话事件。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-08-persistence
```

本章监听 `http://localhost:8108`。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/MemoryController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

沿用第5章的 Session API，通过 JDBC 持久化会话事件。模型请求仍使用 EventFilter.lastN(12) 选择上下文。DELETE 删除新会话及其事件。

从旧版切换时，先停止旧版进程。启动导入器按原会话 ID 和 sequence_id 一次性复制旧表中的系统、用户和助手文本。旧 JDBC 实现只保存已有文本，完整工具往返无法从中恢复。导入在 PostgreSQL 事务内完成，保留旧表供回退，并通过迁移记录避免重启后重新导入已删除的会话。

## 运行与观察

```bash
curl -sS http://localhost:8108/conversations/demo/chat \
  -H 'Content-Type: application/json' \
  -d '{"question": "记住我的学习目标是掌握RAG"}'
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

发送目标后重启应用，使用相同会话追问仍能回答；DELETE 后数据库上下文清空。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

给不同课程增加会话前缀。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第08章](../exercises/answers/08.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。
