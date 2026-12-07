# 第20章 · 可观测性与进阶综合项目

启动 PostgreSQL 后运行 `./scripts/run.sh chapter-20`。按 [requests.http](requests.http) 导入资料、创建报告任务并运行，或以[自动回归](../README.md#本地验收)运行全部故障用例。

调用 `/reports/{id}/run` 时，同一次请求的步骤共享 `traceId`。在任务记录中对照 `stage`、`outcome`、`millis`、`tokens` 和 `detail`，在 Actuator 中观察 `advanced.workflow.step`、`advanced.workflow.tokens`、`advanced.retrieval`、`advanced.model` 和 `advanced.mcp`。应用使用 Micrometer Observation 关联请求及阶段，返回本地持久化步骤追踪供教学检查。

## 动手练习与验收

**复现归因错误。** 在 `ReportWorkflow.runStep` 中暂时把 `case COLLECT` 的归因固定为 `"retrieval"`，重新打包后运行综合章回归。测试在同一个 `COLLECT` 阶段分别注入 Embedding 服务 503 和生成模型 429。前一个用例通过，后一个用例会得到错误的 `detail`。

```bash
mvn -Padvanced -pl advance-chapters -am package
python3 scripts/smoke_advanced.py --check capstone
```

**修正并验收。** 在检索回调处保留检索失败的来源，在模型调用边界保留模型失败的来源。重新打包并运行相同回归，确认两次失败都停在 `COLLECT` 等待重试。依赖恢复后，应从该检查点重新执行，再推进到目录阶段。

继续观察草稿阶段的限流与超时、MCP 断开及恢复。检查剩余步骤和再次执行后的状态，并核对报告引用与检索记录。

<details><summary>参考答案</summary>

`COLLECT` 阶段的 Embedding 服务 503 记录为 `detail=retrieval`，生成模型 429 记录为 `detail=model`。两次都保留相同的任务阶段，重试成功的记录仍来自 `COLLECT`，然后任务进入 `CATALOG`。草稿阶段的限流和超时记录为 `model`，目录阶段的 MCP 断开记录为 `mcp`。持续失败触及预算会结束为 `exhausted`。

</details>

## 选做 · 截图检索

沿用第12章的多模态请求，把包含 Spring AI 术语的 PNG 或 JPEG 截图上传到 `/knowledge/screenshot`。接口先提取检索短语，再送进模块化 RAG，返回转述与检索结果。事先写下预期文档 ID，审核命中、引用和回答依据。若转述遗漏了关键术语，记录截图识别与检索各自的结果。
