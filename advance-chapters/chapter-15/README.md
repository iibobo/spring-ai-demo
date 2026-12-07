# 第15章 · RAG 评估基线

回顾[第7章](../../chapter-07-rag/README.md)的显式向量检索和[第9章](../../chapter-09-observability/README.md)的效果评估。本章把「检索到了什么」「回答引用了什么」「回答是否正确」分成可独立检查的结果。

## 运行与观察

启动 PostgreSQL 后运行 `./scripts/run.sh chapter-15`，执行 [requests.http](requests.http) 中的入库和问答请求。从 `KnowledgeEndpoints` 跟进 `KnowledgeLab.ask` 的基线路径。片段 ID 形如 `course/rag#1`，对应稳定的文档 ID `course/rag`。模型回复中的每个片段 ID 必须属于实际检索结果，以便区分可核查引用、无效引用和拒答。

用模型协议桩运行[高级测试](../README.md#本地验收)。选做时用真实服务执行：

```bash
python3 scripts/evaluate_advanced.py --top-k 3 --model '填写实际模型与版本'
```

报告逐题记录预期文档、实际命中、引用状态、检索耗时和 token 用量。Hit@K 的分母是有预期文档的题，库外问题单独看拒答。语义分数留给人工检查。

## 动手练习与验收

将 Top K 从 3 改为 1，用同一份题集对比两份报告。任选一道命中且引用合法的题，依据源文档给回答打 0–2 分。

<details><summary>参考答案</summary>

用 `--top-k 1 --output /tmp/advanced-top1.json` 另存报告。核对 `hits / gradedRetrievalCases` 能复算 Hit@K。回答无依据或错误记 0，核心正确但遗漏记 1，正确且引用支持结论记 2。即使 Hit@K 和引用合法，语义分数也可能为 0。

</details>
