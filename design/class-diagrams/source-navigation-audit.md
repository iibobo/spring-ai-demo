# 源码跳转检查报告

日期：2026-11-20。目标：Spring AI 2.0.2，IDEA 2026.2，插件 0.2.2。

## 验证结果

六张类图的 **177/177 个可见类与方法入口实际打开成功**，无歧义、未映射或未找到项。检查通过插件实际执行 IDEA 导航，以最终 `opened` 状态计数，不将请求受理记为成功。

| 类图 | 类入口 | 方法入口 | 实际打开 |
|---|---:|---:|---:|
| 1. 核心调用 | 12 | 31 | 43/43 |
| 2. 数据结构 | 10 | 19 | 29/29 |
| 3. Advisor | 13 | 17 | 30/30 |
| 4. 会话记忆 | 6 | 12 | 18/18 |
| 5. 工具调用 | 8 | 16 | 24/24 |
| 6. RAG 与向量存储 | 9 | 24 | 33/33 |

## 核对范围

- 独立符号：54 个类、113 个方法；部分符号重复出现在不同类图中，每个可见入口均验证。
- JVM 声明核对：167/167 通过；IDEA 外部索引：54/54 个全限定类名可解析。
- 插件编译及 301 项 HTTP/导航契约检查通过；skill 的 5 项生成器测试和格式校验通过。

## 修复内容

插件优先匹配全限定类自身的精确方法声明，避免覆写方法与父接口被同时列为候选；候选项使用实际声明类。移除简单类名兜底，嵌套类使用完整路径，继承方法映射到实际声明类。

修正 `ChatMemory.add(conversationId, messages)` 的 List 重载及 `VectorStore.delete(filterExpression)` 的 Filter.Expression 重载。两个入口均在本次真实导航中通过。可选 `source-navigation` Maven 模块提供 Ollama、Anthropic 等依赖供 IDEA 索引。

## 证据与使用条件

- [实际打开记录（0.2.2）](audits/source-navigation-open-audit.json)
- [JVM 声明报告](audits/source-navigation-jvm-audit.json)
- [IDEA 索引报告](audits/source-navigation-index-audit.json)
- [符号映射](spring-ai-source-map.json)

从 IDEA Tools 菜单的插件入口打开 HTML；普通 file 页面没有插件配对连接。其他项目须先导入对应版本依赖并完成索引，有 sources JAR 时打开源码，否则可进入反编译视图。本次结论仅针对已核对的项目、版本和映射。

Skill 已增加严格覆盖、重载语义及声明/索引/实际打开三层验收要求。独立复制生成与产物迁移检查已执行；迁移临时文件的浏览器访问受到工具限制，未宣称该临时页面完成视觉验收。
