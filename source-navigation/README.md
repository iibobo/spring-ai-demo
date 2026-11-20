# 类图源码导航依赖

此模块只为 IDEA 建立类图相关依赖的索引，不包含应用代码，也不会调用模型。

在 IDEA 的 Maven 工具窗口中勾选 **Profiles → source-navigation**，然后执行 Reload All Maven Projects。下载源码可使用 Maven 工具窗口的 Download Sources。

```bash
mvn -Psource-navigation -pl source-navigation dependency:resolve dependency:sources
```

模块继承根项目的 Spring AI BOM 版本。默认构建不启用此 profile；各章节应用无需依赖本模块。源码下载完成后，仍须在 IDEA 中激活 profile 并同步，命令行下载本身不会建立 IDEA 项目索引。
