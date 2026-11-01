# 第07章：文档入库与 RAG

## 学习目标

完成本章后，能解释并运行「文档入库与 RAG」，并完成一个小步改造。

## 准备与启动

先从仓库根目录启动数据库：`docker compose up -d --wait`。使用 embedding-3 的1024维输出；更换维度需迁移或重建向量表。

在仓库根目录运行：

```bash
./scripts/run.sh chapter-07-rag
```

本章监听 `http://localhost:8107`。

## 阅读顺序与调用链

1. 阅读本章 `pom.xml`，观察本章新增的依赖。
2. 阅读 `src/main/resources/application.properties`，与共享的 `course-defaults.properties` 对照。
3. 从 `src/main/java/dev/learning/chapter/KnowledgeController.java` 的 HTTP 入口开始，跟踪到 Spring AI 调用。

先显式检索再生成，便于观察两个阶段。TokenTextSplitter 切分，Embedding 生成1024维向量，pgvector 检索；来源来自真实命中文档。提示词不能保证每个引用都正确，需用评估集核对。

## 运行与观察

先入库：`curl -X POST http://localhost:8107/knowledge/ingest`。

```bash
curl -sS http://localhost:8107/knowledge/ask \
  -H 'Content-Type: application/json' \
  -d '{"question": "ChatMemory能保存完整聊天历史吗"}'
```

也可打开本目录的 `requests.http` 逐条执行。

## 验收

先入库；重复入库仍为4片段；回答返回 sources；无命中时不调用聊天模型。

先解释结果，再尝试改代码。真实模型输出不固定，不要用整段文字完全相等作断言。

## 动手练习

让 topK 成为有上下限的请求参数。

完成后再次执行本章请求，核对正常输入与边界输入。参考答案见 [第07章](../exercises/answers/07.md)。

## 常见问题

- 401/403：检查通用 API 密钥与模型权限，套餐额度不能直接替代通用 API 余额。
- 429：检查限额，降低调用频率；不要无限重试。
- 502：检查上游与配套服务。示例有意不向调用方泄露上游原始错误。
- 本章只用于本机单人学习。身份认证、完整历史审计和租户隔离不在此示例实现范围内。

## 导入自己的笔记

`POST /knowledge/documents` 接收 `documentId` 与 `text`，可导入纯文本或 Markdown。相同 documentId 会替换旧片段；教学实现先删后写，中间失败需重新导入。最大10万字符，资料内容会发送给云端 Embedding。示例请求见 requests.http。
