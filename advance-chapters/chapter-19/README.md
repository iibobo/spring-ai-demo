# 第19章 · 可恢复的工作流与 Agent

回顾第13章后，启动 PostgreSQL，设置 `ADVANCED_LAB_FAULTS=true`，运行 `./scripts/run.sh chapter-19`。从 [requests.http](requests.http) 创建报告，跟踪 `ReportWorkflow` 的阶段与事务。

固定流程走收集、草稿和检查；Agent 可在白名单内选择是否查询目录。若任务携带已确认的进度动作，执行放在最后。每次 `advance` 提交一个检查点，`run` 连续推进到完成、重试或预算耗尽。每次尝试消耗一个步骤，时间预算从创建任务开始计入，重新启动进程会继续使用原截止时间。

## 动手练习与验收

创建并确认进度动作，再将其 ID 附到报告任务。推进到 `APPLY` 时，调用 `advance?interrupt=true`，随后停服务并重启。重跑同一步，比较进度写入次数和任务日志。另建一条只有一步预算的任务。

<details><summary>参考答案</summary>

故障请求返回 503，进度已经提交，任务仍停在 `APPLY`。重启后用相同任务 ID 推进，已有执行标记使业务写入只发生一次，任务进入 `DONE`。一步的任务返回 `exhausted`，记录 `step_budget`。

</details>
