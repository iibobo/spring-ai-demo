# 验证记录

验证日期：2026-11-01。环境：macOS arm64、Microsoft OpenJDK 17.0.20.1、用户现有 Maven 3.6.3、Docker 29.8.2。

## 构建

使用用户现有 Maven，依赖临时缓存放在 `/tmp/spring-ai-course-m2`：

```bash
/Users/simon/Developer/apache-maven-3.6.3/bin/mvn \
  -Dmaven.repo.local=/tmp/spring-ai-course-m2 -B verify
```

根项目、公共模块和14个章节全部构建成功。Maven 阶段负责编译与打包；运行行为由以下 Python 冒烟脚本验证，没有将“无单元测试”报告当作运行验证。

## 运行验证

执行 `python3 scripts/smoke.py --database` 全部通过。模型端使用仅监听本机的 OpenAI 兼容协议桩，真实启动各章节的可执行 Spring Boot jar。

- 第1—3章：HTTP 请求、文本与 usage 返回、空问题400、提示词参数、结构化 Java 对象转换。
- 第4章：SSE token 与 done 事件。
- 第5章：相同会话上下文、不同会话隔离、清空记忆。
- 第6章：协议桩真正发起 tool_calls，Java 执行工具后将 tool 消息交回模型。
- 第7、14章：真实 PostgreSQL + pgvector，1024维向量入库、重复更新、检索、来源返回、个人笔记导入与参数校验。重复入库后 SQL 核实每张表各4个种子片段，无副本累积。
- 第8、14章：真实 JDBC 记忆；停止并重新启动应用后，模型请求仍携带之前保存的用户消息。
- 第9章：健康端点、每分钟20次限流，超额返回429。
- 第10、11章：真实 Streamable HTTP MCP 初始化、工具发现、远程执行与模型工具循环。
- 第12章：multipart 图片字段到模型 image_url 内容的协议转换；此项不验证真实视觉识别效果。
- 第13章：自主工具循环最多4轮，达到上限返回 exhausted。
- 第14章：固定工作流、Agent、健康端点；开启 mcp profile 后远程工具可用；SSE 可用。

启动脚本通过 Bash 语法检查；Python 脚本通过语法检查。源码已统一格式化。

## 验证边界

没有读取真实 API Key，没有调用智谱云端，因此没有验证账户模型权限、实际费用、真实模型工具选择、语义检索质量、截图识别准确率及回答质量。协议桩使用确定性向量，仅验证集成链路。

提供20条固定评估题和 `scripts/evaluate.py`；填写真实密钥、启动第7章并入库后运行。脚本自动记录检索来源，语义评分由人工填写。

网页静态资源已打包，未进行浏览器视觉验收。

测试数据库已停止，保留种子文档与数据卷；测试专用 smoke-notes 记录已删除。下一次运行数据库章节前执行 `docker compose up -d --wait`。

## 高级篇第15–20章

验证日期为 2026-12-07。JDK 25 下全量 Maven `verify` 通过，JDK 17 下 Maven `validate` 读取初级篇 reactor 通过。

`python3 scripts/smoke_advanced.py` 使用本地协议桩、真实 PostgreSQL/pgvector 和真实 MCP HTTP 调用。验证了入库回滚、实际命中与引用校验、会话裁剪及隔离、并发幂等、进程重启后的任务恢复、截图到检索、限流与超时，以及 MCP 恢复和重试预算。

高级评估脚本用本地协议桩完成基线、模块化检索、查询改写和主题过滤四组对照，每组 20 道题。验证覆盖指标计算与集成行为。真实模型的语义质量、用量和成本需按课程中的选做实验记录。
