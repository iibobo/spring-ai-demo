# 第18章 · 受控工具调用与 MCP

回顾第6、10、11章，启动 PostgreSQL，再运行 `./scripts/run.sh chapter-18`。本章无需模型密钥。用 [requests.http](requests.http) 观察目录读取和进度更新。

`/catalog/{topic}` 通过真实 MCP 客户端访问本章 Server。`/mcp` 只接受课程目录的服务身份，该身份也只能访问 MCP。进度更新通过用户认证的业务接口完成。沿 `LabIdentity` → `ProgressEndpoints` → `ProgressLab` 阅读，检查确认绑定的用户、请求 ID 与进度值。确认和执行分别留审计记录，执行标记与进度更新在同一个数据库事务中。

## 动手练习与验收

先提出动作，尝试直接执行；再用另一用户确认。以原用户确认后并发执行两次，读回进度和审计。

<details><summary>参考答案</summary>

直接执行返回 409，其他用户无法读取自己的权限范围之外的动作，返回 404。已确认动作的两次执行都返回 `applied=true`，进度更新次数只加 1；审计中该 ID 各有一条 `proposed`、`confirmed`、`applied`。

</details>
