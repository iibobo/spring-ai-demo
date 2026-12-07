# 第17章 · Advisor 链与会话上下文

回顾第5章和第8章后，运行 `./scripts/run.sh chapter-17`。本章用进程内事件仓库实验，无需 PostgreSQL。通过 [requests.http](requests.http) 查看 Advisor 排序、普通对话和 SSE。

从 `SessionLab` 跟进 `SessionAdvisors`。Turn Advisor 管理一轮调用与压缩，Memory Advisor 从活动视图恢复模型上下文。达到 3 轮时，压缩保留最近 2 轮的上下文，较早事件仍在会话日志中。`legacy=true` 保留原请求参数，切换到独立的 Session API 消息窗口作为对照，使用 `EventFilter.lastN(4)` 选择上下文。仓库随进程退出清空。

## 动手练习与验收

Alice 用同一会话提交三轮不同标记，再发起 SSE 追问。Bob 用相同会话 ID 追问。用[本地模型桩](../../scripts/smoke_advanced.py)检查最后发送到模型的真实消息。

<details><summary>参考答案</summary>

Alice 的第四次请求包含最近标记，首轮标记已被裁剪。Bob 的模型请求和 Alice 的另一会话都不包含该标记。路由里的会话 ID 由认证用户名限定，`alice:shared` 与 `bob:shared` 使用不同事件流。对照 `/sessions/advisors` 的两个顺序值。

</details>
