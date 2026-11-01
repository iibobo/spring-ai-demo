# 环境准备与排错

1. `java -version` 确认 JDK>=17；本项目固定 Spring Boot 4.0.5 + Spring AI 2.0.2。
2. `MAVEN_CMD=/绝对路径/bin/mvn ./scripts/run.sh chapter-01-chat` 可显式指定 Maven。
3. 在智谱开放平台确认通用 API 有余额、目标模型可用，复制 `.env.example` 为 `.env`，只在本地填写密钥。
4. 默认 base URL 是完整 API 根地址 `https://open.bigmodel.cn/api/paas/v4`；2.0 客户端会追加 `/chat/completions` 或 `/embeddings`，不要额外添加 `/v1`。
5. 默认聊天模型 glm-5.3-flash；若账户未开放，修改 ZHIPU_CHAT_MODEL。视觉与 Embedding 使用各自模型配置。
6. RAG 前运行 Docker Compose，等待数据库 healthy，再入库。初次入库和提问都会调用云端 Embedding。

## 为什么没有完整前端工程

页面用原生 HTML/JS，随 Spring Boot 静态资源启动，不需要 Node.js。第4章展示 SSE，第12章上传截图，第14章提供整合操作入口。先阅读后端调用，再观察页面网络请求。

## 常见故障

- Maven 下载失败：检查网络与镜像配置。当前用户目录存在 `~/.m2/setting.xml`，Maven 默认读取的是 `settings.xml`；如需前者请显式传 `-s`。
- 端口占用：停止另一个章节进程或通过 SERVER_PORT 覆盖端口，同时修改请求地址。
- 向量维度不匹配：Embedding 与数据库列必须都是1024维；修改模型或维度后重新建独立表并重新入库，不要直接复用旧向量。
- 检索无结果：检查是否入库、阈值是否过高，再看返回的 sources，最后才调整提示词。
- 会话重启后丢失：第5章使用内存窗口，第8、14章使用 JDBC。三者都不是完整聊天历史。
- MCP Client 启动失败：先启动第10章，确认8110端口可达。

所有接口用于本机单人教学。若扩展到多人场景，应先为会话和知识库增加用户认证与归属校验。

## Spring AI 2.0 与旧教程的差异

本项目使用 2.0.2：OpenAI 兼容客户端基于官方 Java SDK，聊天模型配置为 `spring.ai.openai.chat.model`，不是旧教程中的 `chat.options.model`。运行时 `.options(...)` 接收选项 Builder；综合章视觉接口展示了独立切换模型的方法。公共配置不设置各章的模型开关，避免 `spring.config.import` 的优先级覆盖章节配置。
