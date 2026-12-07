# 第16章 · 模块化 RAG 与入库更新

沿用[第15章](../chapter-15/README.md)的语料和题集，比较显式检索、模块化检索、查询改写和元数据过滤。把初级篇「先删再写」改为「先生成完整版本，再切换可见版本」。

## 运行与观察

启动 PostgreSQL 后运行 `./scripts/run.sh chapter-16`，依次执行 [requests.http](requests.http)。阅读 `KnowledgeLab.ask` 中的 `RetrievalAugmentationAdvisor`、`RewriteQueryTransformer` 和 `VectorStoreDocumentRetriever`，对照响应的命中与耗时。查询改写本身也需要一次模型调用，`retrievalMillis` 只度量向量检索。响应里的 token 用量来自最终答案调用。

入库以资料内容生成版本 ID，同一版本可重复写入。查询先读活动版本，再按版本和可选主题过滤。旧版本保留在本地向量表，中断回滚后仍可查旧版本。启用 `ADVANCED_LAB_FAULTS=true` 后可用请求里的 `interrupt` 参数重现实验。

```bash
python3 scripts/evaluate_advanced.py --base http://127.0.0.1:8116 --compare --model '填写实际模型与版本'
```

## 动手练习与验收

**复现评估误判。** 在 `scripts/evaluate_advanced.py` 的 `evaluate` 中，暂时把 `targets` 改成所有带 `expectedDocumentId` 的行，令 `hits = sum(row["hitAtK"] is True for row in targets)`。运行以下回归。固定应答会在过滤组命中全部 5 道主题内题，但旧分母会得到 5/17。

```bash
python3 scripts/smoke_advanced.py --check evaluation_scope
```

**修正并验收。** 根据预期文档标识将题目分成主题内、主题外和原本无答案三类。仅用主题内题目计算过滤组的 Hit@K，另报主题外拒答率和无答案题的拒答数。修改后重新运行回归，并用上一节的评估命令检查报告。基线组仍使用全部 17 道有答案的题。

**入库故障实验。** 提交带新标记的 RAG 资料，先中断发布，查询确认仍命中旧内容。同一资料发布成功后再次查询。对同一个问题，分别指定匹配与不匹配的主题，核对模型输出所附的来源。

<details><summary>参考答案</summary>

在完美应答夹具上，过滤组的 `hits / gradedRetrievalCases` 为 5/5，`outOfTopicRefusals / outOfTopicCases` 为 12/12，原本无答案题拒答为 3/3。请求失败仍计入所属分母，并记为未命中或未拒答。真实模型的结果会随实际输出变化。

先执行故障请求，HTTP 503 后活动版本保持原值。去掉 `interrupt`，新版本号与初始版本不同，且命中文本出现新标记。指定 `topic=rag` 后所有来源的 `documentId` 都等于 `course/rag`。相似度阈值可能使其他主题返回空，归入拒答。

</details>
