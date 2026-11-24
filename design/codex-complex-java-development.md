# 用 Codex 开发复杂 Java / Spring 系统

对于复杂 Java / Spring 系统，我推荐的起点是 **战略 DDD 划业务边界，按业务切片小步交付，把架构规则和业务不变量变成 CI 检查，再让 Codex 在明确的范围内实施。**

资深工程师通常先问四件事：**谁说了算，什么绝不能发生，怎么证明改对了，上线出问题怎么处理。** 这些答案一旦进入工单、代码、测试和发布流程，换一个开发者、换一个 Codex 会话，也能继续推进。OpenAI 的大型内部项目采用了这种思路，用简短的 `AGENTS.md` 导航、仓库内的版本化知识和自动化架构检查来支撑 Codex 开发。DORA 的研究也发现，AI 会放大团队现有工程体系的优缺点。 [OpenAI Harness Engineering 案例](https://openai.com/index/harness-engineering/) · [DORA 研究](https://dora.dev/research/2025/dora-report/)

## 一、先把业务和代码边界定清楚

**从一条真实业务流程开始建模。** 例如选「收款到账到凭证入账」，让财务、业务、研发和测试一起走一遍正常、失败、撤销与人工处理。可以用 EventStorming 梳理流程，再用 DDD 的限界上下文明确支付、账务、对账各自负责什么。每个模块记录负责人、数据写入权、公开接口或事件，以及允许依赖的模块。需要记录的关键取舍用 ADR 写明背景、决定和后果。 [EventStorming](https://www.eventstorming.com/) · [DDD 领域分析](https://learn.microsoft.com/en-us/azure/architecture/microservices/model/domain-analysis) · [ADR](https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions)

**新建 Spring Boot 系统，我会优先考虑模块化单体。** 适用前提是业务边界仍在演进，且没有明确的独立部署、数据隔离或故障隔离要求。按业务能力组织包，例如 `payments`、`ledger`、`reconciliation`，每个模块公开少量业务操作，把内部规则和持久化封装起来。用 Spring Modulith 的 `ApplicationModules.of(Application.class).verify()` 检查循环依赖和对模块内部类型的访问，有特殊规则时再加 ArchUnit。表的写入权、事务原子性和接口兼容性则用数据库约束、权限与集成测试验证。 [Spring Modulith 验证](https://docs.spring.io/spring-modulith/reference/verification.html) · [ArchUnit](https://www.archunit.org/userguide/html/000_Index.html) · [Monolith First](https://martinfowler.com/bliki/MonolithFirst.html)

**已经上线的大系统，从一个入口渐进改。** 先用脱敏样例和回归测试记录现有行为，把存量架构违规建成基线，CI 拦住新增违规。再挑一条业务链路比较新旧结果，保留单一生产写入路径，验证对账后逐步切流。数据库变更演练从上一版本升级，分别设计应用版本回退和业务数据纠正。 [Strangler Fig](https://martinfowler.com/bliki/StranglerFigApplication.html) · [ArchUnit 冻结规则](https://www.archunit.org/userguide/html/000_Index.html#_freezing_arch_rules) · [兼容迁移](https://martinfowler.com/bliki/ParallelChange.html)

## 二、按业务里程碑协调多个团队

把跨团队目标拆成**能演示、能核对的业务结果**。例如「支付到入账」的里程碑可以用一笔测试交易验收。业务人员能从支付单查到对应凭证，对账发现差异时能定位来源和处理人。由一位负责人维护里程碑，记录验收场景、各模块负责人、上下游依赖和阻塞项。每张工单关联里程碑，并交付一个可单独验证的结果。

公共接口、事件或数据库结构需要多人配合时，先由相关模块负责人确认兼容窗口和合并顺序，再并行实现。团队在同一看板维护待决事项、决策人和下一步。Codex 的交接更新到工单，记录已合并变更、当前分支、已验证场景和未解决的问题。 [DORA 可视化管理](https://dora.dev/capabilities/visual-management/) · [兼容迁移](https://martinfowler.com/bliki/ParallelChange.html)

## 三、让 Codex 按一张工单、一个可验收结果推进

| 阶段 | 实际做法 |
|---|---|
| **开工** | 工单写清目标、本次范围、业务例子、失败场景和验收条件。让 Codex 先梳理现有调用链、事务边界、受影响模块与待确认规则。 |
| **实现** | 一个 PR 尽量交付一个可独立验证的业务结果，例如「支付回调重复到达时只入账一次」。建立失败测试，再实现最小改动。 |
| **验证** | CI 跑领域规则、架构检查和关键数据库集成测试。并发、唯一约束、真实提交和迁移用 Testcontainers 跑与生产同类的数据库。 |
| **评审** | 用 Codex `/review` 查看固定的分支差异。模块负责人检查实现，业务负责人确认账务口径，数据库负责人审查高风险迁移。合并条件由分支保护执行。 |
| **发布** | 给高风险改动写清灰度范围、停止条件、回退步骤和上线后指标。账务场景直接看重复入账、对账差异和待处理积压。 |

[DORA 小批量交付](https://dora.dev/capabilities/working-in-small-batches/) · [Spring Boot Testcontainers](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html) · [Codex Review](https://learn.chatgpt.com/docs/code-review?surface=app) · [GitHub CODEOWNERS](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-code-owners)

### 让规则、测试和审批可追溯

关键规则记录定义、负责人和验收样例。口径变更时注明生效条件，以及历史记录、迟到事件和重跑批次应该使用的规则版本。工单链接业务规则，PR 链接验收场景、测试和对应提交的 CI 结果。规则与现有行为发生冲突时，由规则负责人确认预期，再同步更新规格与测试。

为账务、权限、迁移和交付配置设定相应的审批人。修改关键测试预期、变更必需检查或更新架构违规基线，也需要相应负责人审查理由和影响。用受保护分支要求负责人审批与 CI 通过，并在新增提交后重新验证。 [GitHub 分支保护](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches)

如果账务和工程都必须签核，分别为两个团队设置必需审批，并启用审查差异变更后撤销旧审批的设置。同一路径列出多个 `CODEOWNERS` 时，其中任一所有者批准即可满足代码所有者审批要求。GitHub 组织仓库可以用 Rulesets 的 Required reviewers 按路径要求各团队分别批准。 [GitHub CODEOWNERS](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-code-owners#codeowners-and-branch-protection) · [GitHub Rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets#required-reviewers)

### 用业务样例验收入账

以**同一本账簿、同币种入账**为例，一张工单可以写清四条验收规则：

- 一张凭证借贷平衡，由财务负责人确认金额精度、舍入和会计日期。
- 同一业务来源用同一个幂等键提交相同内容，并发或超时重试都只产生一次入账。同键不同内容返回冲突。
- 任一分录写入失败，整笔入账回滚。测试还要覆盖数据库已提交、响应却丢失后再次提交的情况。
- 冲正生成关联原凭证的新记录，并能在审计和对账中追溯。

数据库唯一约束为同键并发去重提供最后一道保障，本地事务保证一张凭证的分录原子提交。测试在真实提交下验证这两个行为。 [Square 复式记账工程案例](https://developer.squareup.com/blog/books-an-immutable-double-entry-accounting-database-service/) · [Spring 测试事务](https://docs.spring.io/spring-framework/reference/testing/testcontext-framework/tx.html)

按业务范围补充以下验收场景，由业务负责人确认输入、预期凭证、拒绝原因或对账结果，再由 Codex 将样例转成自动化测试。

- **不同请求并发扣款。** 如果账户禁止透支，设余额为 100，两笔使用不同幂等键的请求同时各扣 80。用两个独立的数据库事务验证至多一笔成功，余额检查和扣减在并发下仍然一致。 [PostgreSQL 事务隔离](https://www.postgresql.org/docs/current/transaction-iso.html)
- **入错账户仍能被对账发现。** 将逐笔对账纳入日常运行，按业务键比对渠道、支付和账本的独立记录。构造借贷平衡但记入错误账户的凭证，验证系统能发现差异并定位涉事交易。 [Stripe Ledger 工程案例](https://stripe.dev/blog/ledger-stripe-system-for-tracking-and-validating-money-movement)
- **规则变更后仍能复算历史结果。** 保存交易使用的规则版本、关键参数的快照或不可变引用，以及业务日期和系统记录时间。用日切、迟到数据和追溯更正的样例验证选用的规则与计算结果。需要同时查询当时已知状态和后来纠正的历史时，可以评估双时态建模。 [Fineract 业务日期](https://fineract.apache.org/docs/stable/#_introducing_business_date_into_fineract_community_version) · [双时态历史](https://martinfowler.com/articles/bitemporal-history.html)

### 跨系统交易要写清失败后的处理方式

例如外部付款请求超时，交易进入**待确认**状态。系统按业务流水号查单，再根据渠道契约决定继续等待、用原幂等标识重试或转人工处理。明确哪个系统提供最终结果、回执和查单冲突时怎样处理，以及何时进入对账。验收覆盖渠道已受理但响应丢失、迟到回执、重复回调和恢复重放。

本地入账后必须通知下游时，可以在入账事务中一起写入 Outbox 记录，提交后再异步投递。消费方按事件标识去重。对有顺序要求的业务，单独约定顺序范围并验证乱序处理。 [AWS Transactional Outbox](https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/transactional-outbox.html)

### 发布后能发现问题，也能恢复

为关键业务链路约定观察窗口、告警阈值和处理人。例如「待确认交易超过约定时限」时，由值班人员按业务流水号查调用记录和回执，核实状态后处理积压。发布前演练适用的恢复步骤，包括应用回退、备份恢复或事件重放。恢复后检查对账差异与待处理记录，由业务负责人确认处理结果。 [Google SRE 服务目标](https://sre.google/workbook/implementing-slos/)

## 四、Codex 的 Skill、插件和现成方案怎么选

根 `AGENTS.md` 写项目地图、验证命令和通用约束。模块规则放到对应目录，长期业务口径和架构决策进入版本化文档。**Skill 用来复用工作步骤，CI 用来强制执行规则。** 每张工单开独立会话，通过工单、相关文档和分支交接。独立模块可以用不同 Git Worktree 并行，共用表结构、公共契约或同一套账务规则的变更由同一负责人协调顺序。GitHub、Linear 等插件或 MCP 在需要读真实工单和 PR 时接入，按职责授权。 [Codex 定制](https://learn.chatgpt.com/docs/customization/overview) · [AGENTS.md](https://learn.chatgpt.com/docs/agent-configuration/agents-md) · [Git Worktrees](https://learn.chatgpt.com/docs/environments/git-worktrees)

给 Codex 和连接器配置完成任务所需的最小权限。在隔离的开发或测试环境中使用合成或经批准的脱敏数据。生产凭证和部署权限由独立发布流程管理，审批和部署记录关联到实际发布的版本。 [Codex 安全实践](https://learn.chatgpt.com/docs/enterprise/security-cookbook)

| 方案 | 什么时候选 |
|---|---|
| **你已安装的 Matt Pocock Skills** | **现在就可以用。** `grilling` 推敲需求和方案，`domain-modeling` 沉淀术语和 ADR，`codebase-design` 收紧模块接口，`tdd` 从行为测试开始，`code-review` 分别核对工程规范和需求。 [技能仓库](https://github.com/mattpocock/skills) |
| **OpenSpec** | **已有系统、需求持续变化。** 从正在改动的一条规则开始写增量规格，完成后归档进长期规格。适合先在单模块试点。 [存量项目指南](https://github.com/Fission-AI/OpenSpec/blob/main/docs/existing-projects.md) |
| **GitHub Spec Kit** | **团队希望统一需求、计划、任务和验收产物。** 提供正式的 Codex 集成。 [Codex 集成指南](https://github.github.com/spec-kit/integrations/codex.html) |
| **Superpowers / BMad** | 想要打包的设计、TDD、Worktree 和评审流程，看 **Superpowers**。涉及多个业务主题，需要把产品、架构和迭代规划串起来，再评估 **BMad**。你现有的技能已经覆盖前者的主要开发环节。 [Superpowers](https://github.com/obra/superpowers#codex-app) · [BMad 规划路径](https://github.com/bmad-code-org/BMAD-METHOD/blob/main/docs/plan/choose-a-planning-path.md) |

DDD、小批量交付和自动化验证可以作为长期工程底座。AI 工作流工具适合通过试点选型。Thoughtworks 在 **2026 年 11 月**把 OpenSpec 和 Matt Pocock Skills 都列为 **Trial（试用）**。如果你的目标包括复用现成贷款、存款或会计能力，还可以用真实业务案例评估 Apache Fineract 的覆盖范围、集成和迁移成本。 [OpenSpec Radar](https://www.thoughtworks.com/radar/tools/openspec) · [Matt Pocock Skills Radar](https://www.thoughtworks.com/en-us/radar/tools/mattpocock-skills) · [Apache Fineract](https://fineract.apache.org/)

### 按实际瓶颈补充工程能力

| 瓶颈 | 可采用的方案 |
|---|---|
| **大型 Maven 仓库的 CI 反馈慢** | PR 的快速检查覆盖受影响模块及下游消费者。根构建配置或共享依赖变更时扩大检查范围，在合并或发布前保留完整验证。Maven 的 `-am` 纳入上游依赖，可用 `-amd` 纳入下游模块。 [Maven Reactor](https://maven.apache.org/guides/mini/guide-multiple-modules.html#command-line-options) |
| **独立发布的服务频繁出现兼容问题** | 用 Spring Cloud Contract 验证 API 和消息契约。需要按目标环境的实际部署版本判断兼容性时，可以评估 Pact Broker 的 `can-i-deploy`。数据库迁移单独验证新旧应用与新 Schema 的共存窗口。 [Spring Cloud Contract](https://docs.spring.io/spring-cloud-contract/reference/) · [Pact 部署检查](https://docs.pact.io/pact_broker/can_i_deploy) |
| **费率、计息或审批规则难以审阅** | 先用决策表明确输入、优先级、默认结果和边界样例。需要独立发布或跨系统复用规则时，再评估可执行的 DMN，并将实际命中的版本与业务结果关联。 [OMG DMN](https://www.omg.org/dmn/) |

## 你现在可以怎么开始

[Spring AI Demo](../README.md) 已经有 [AGENTS.md](../AGENTS.md)、`mvn verify` 和冒烟脚本。可以先用**第 8 章的一条持久化需求**练一次完整流程。要试验金融领域建模，可以另开一个小 Spring Boot 项目，把同币种入账做成可复制的参考实现。

### 参考实现与试点验收

选一条最小端到端业务切片，打通业务入口、规则校验、数据库入账、凭证查询和自动验收。在参考项目中用 Maven Wrapper 固定 Maven 版本，统一 JDK 和测试数据库版本。让工程师、Codex 和 CI 都通过同一入口运行验证，例如 `./mvnw verify`，自动建测试库、执行迁移、装载合成样例，并运行领域规则、模块边界和数据库集成测试。 [Maven Wrapper](https://maven.apache.org/tools/wrapper/) · [Spring Modulith 模块测试](https://docs.spring.io/spring-modulith/reference/testing.html)

1. **验证可复现。** 在新检出的仓库里，按文档从头运行同一条命令，得到一致的验收结果。
2. **验证检查确实能拦住错误。** 在试验分支分别移除借贷平衡校验和引入跨模块内部类型引用，确认业务验收与架构检查分别阻止合并。
3. **验证可交接。** 让另一位工程师或一个新 Codex 会话只凭仓库和工单完成第二个真实需求，例如新增一条冲正资格规则，并通过同一套验证。

试点记录验证耗时、人工返工和业务差异。反复出现的工作步骤可以固化成仓库 Skill，能自动识别的错误可以转成 CI 检查。多个团队开始重复搭建这些流程时，再从参考实现提炼共享构建、测试和发布模板，由明确的团队负责升级与维护。这是平台工程中的 Golden Path。 [DORA 交付指标](https://dora.dev/guides/dora-metrics/) · [DORA 平台工程](https://dora.dev/capabilities/platform-engineering/)

给 Codex 的第一条指令可以这样写：

> 先阅读 `AGENTS.md`、本工单和对应模块的规则文档。梳理当前入口、调用链、数据写入位置和事务边界，列出有证据的现状及待确认的业务规则。把需求拆成可独立验证的小改动，每步写明验收场景和验证命令。先提交计划供评审。范围确认后实施第一步，报告实际执行的检查、结果和未验证项。涉及跨模块契约、数据库迁移或业务口径调整时，先把影响和待决策项提出来。

### 高风险变更工单模板

普通工单可以记录目标、范围、验收和验证结果。涉及资金、权限、公共契约或数据库迁移时，可以采用下面的完整模板。开工填写预期，合并和发布时补上实际证据。

```markdown
## 目标与范围
- 里程碑、要交付的业务结果、本次改动边界

## 业务规则与负责人
- 规则文档、确认人、验收样例
- 涉及口径变更时，写明生效条件与历史记录处理方式

## 影响与依赖
- 涉及的模块、接口、事件和数据表
- 所有者、待决事项、兼容窗口和合并顺序

## 失败与恢复场景
- 本次适用的超时、并发、重复、部分失败和人工处理场景
- 各场景的预期状态、处理动作与对账方式

## 验证与审批
- 验收场景对应的测试、验证命令、实际结果和未验证项
- PR、受审提交、CI 记录、审批人

## 发布与恢复
- 灰度范围、观察窗口、告警阈值、停止条件和处理人
- 应用回退或数据纠正步骤，以及恢复后的验证证据
```
