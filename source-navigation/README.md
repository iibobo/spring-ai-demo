# 源码导航依赖

此模块只为 IDEA 建立图中依赖的索引，不包含应用代码，也不会调用模型。

在 IDEA 的 Maven 工具窗口点击 **Add Maven Projects**，选择本目录的 `pom.xml`，完成同步并等待索引。根 POM 当前没有 `source-navigation` profile；将此 POM 作为独立 Maven 项目导入即可。需要下载源码时可使用 Maven 工具窗口的 Download Sources。

```bash
mvn -f source-navigation/pom.xml dependency:resolve dependency:sources
```

模块继承根项目的 Spring AI BOM 版本，不加入默认 reactor，各章节应用无需依赖本模块。命令行下载 JAR 本身不会建立 IDEA 项目索引；`not_found` 应检查 IDEA 实际导入的依赖，同名多模块类仍需选择与图中源码范围一致的候选。
