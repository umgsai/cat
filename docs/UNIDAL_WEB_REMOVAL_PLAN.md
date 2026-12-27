# Unidal Web Removal Plan

本文档是后续移除 Unidal Web 相关依赖的执行计划。后续所有 Web 迁移、路由补齐、JSP 改造和依赖删除操作都应以本文档为主线推进。

## 0. 移除条件清单

更新时间：2026-12-27

`/r/*`、`/s/*` 和 `/mvc/*` 已统一由 `SpringMvcMigrationServlet` 分发。旧 Unidal MVC 桥接层、页面层、标签库及对应的 Maven 依赖已删除。Vue 事务页入口为 `/cat/mvc/vue/r/t`。

父 POM 通过 Maven Enforcer 检查各模块的直接依赖和传递依赖。两个 Model 入口通过 `ApiPayloadBinder` 解析 HTTP 参数。回归验证见 [新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

已清除源码目录中残留的 `CookieFilter.class` 补丁文件。Alibaba Dubbo、Apache Dubbo、Elasticsearch Jetty 和 Java Agent 插件示例均使用 `cat-client:4.2.0`，编译目标为 Java 21。示例接收端优先读取 `x-cat-id`、`x-cat-parent-id` 和 `x-cat-root-id`，缺失时读取对应的旧版 `_cat*MessageId` 字段。Dubbo 和 Java Agent 发送端同时写入两套字段。

### 0.1 2026-06-29 扫描基线

本次基线扫描范围：

```text
pom.xml
*/pom.xml
cat-home/src/main/java
cat-home/src/main/webapp
cat-core/src/main/java
```

命中情况：

```text
Web MVC / lifecycle / PageHandler / BaseJspViewer Java 文件: 147
Java WebRes / web.jsp 文件: 3
JSP/tag 文件中 Unidal taglib 引用: 196
Unidal TLD 文件: 3
Web 相关 Unidal 总命中文件: 344
非 Web 的 org.unidal.cat.message.storage 引用文件: 37
```

说明：`org.unidal.cat.message.storage.*` 属于消息存储链路，和本阶段要删除的 `web-framework`、`WebResServer` 不是同一类依赖，不能和 Unidal Web MVC/WebRes 引用混在一起判断。

### 0.2 必须清零的阻塞项

- [x] 清除外部 Unidal Web 依赖和仓库配置

`cat-home` 和父 POM 已删除 `org.unidal.framework:web-framework`、`org.unidal.webres:WebResServer` 及关联的依赖管理、排除项。依赖仓库和插件仓库均已移除 `unidal.releases`。原 `cat-core` 的 `org.unidal.*:*` 禁用规则已移到父 POM，所有模块在 `validate` 阶段检查。

在根目录执行以下命令。依赖树中应当没有 `org.unidal.*` 坐标。

```bash
mvn -B -ntp dependency:tree '-Dincludes=org.unidal.*:*'
```

- [x] 旧 `/r/*`、`/s/*` Unidal MVC 入口下线

当前映射

```text
cat-home/src/main/webapp/WEB-INF/web.xml
  /r/*   -> spring-mvc-migration-servlet
  /s/*   -> spring-mvc-migration-servlet
  /mvc/* -> spring-mvc-migration-servlet
```

已移除 `SpringMvcServlet` 的启动注册及 `/s/launch` 单独映射。客户端启动请求通过 `/s/*` 到达 `SpringMvcRouterController.launch`。验证方法见[主路径切换验证](CORE_REGRESSION_TESTS.md#主路径切换验证)。

- [x] 删除旧 MVC 桥接层和模块注册类

已删除 `SpringMvcServlet`、`SpringMvcRuntime`、`ReportModule` 和 `SystemModule`。页面枚举随旧页面公共模型一并删除。

用以下命令检查残留引用，预期结果为空。打包后还需核对 `cat-home.war` 和启动 JAR 内嵌 WAR 的 `WEB-INF/classes` 中没有这四个类。

```bash
rg -n 'SpringMvcRuntime|SpringMvcServlet|ReportModule|SystemModule|ModuleMeta|ModulePagesMeta|org\.unidal\.web\.lifecycle' cat-home/src cat-core/src
```

- [x] 删除 Model 和 Logview 的旧页面层

删除 `report/page/model` 和 `report/page/logview` 下共 14 个顶层页面类、`jsp/report/model.jsp` 和 `jsp/report/logview/` 下的 3 个 JSP，同步删除 `META-INF/wizard/webapp/wizard.xml` 中两个页面定义。`report/page/logview/service` 下的 4 个查询服务继续提供实时、历史和远程查询。

`SpringMvcLogviewController` 调用 `logviewModelService`。`/r/m/{messageId}` 默认使用 `jsp/spring/report/logview/logview.jsp`，`header=no` 使用 `logviewFragment.jsp`，`op=vueData` 返回 JSON。`SpringMvcModelController` 通过 `localMessageService` 提供 `r/model/logview` 的 gzip XML。两组接口都支持 `/cat/` 和 `/cat/mvc/` 前缀。Vue 入口见[Vue 页面直达](CORE_REGRESSION_TESTS.md#vue-页面直达)。

- [x] 删除 Monitor 和 Router 的旧页面层

删除两组旧页面的 14 个顶层 Java 类、无调用方的 `monitor/HttpStatus`、`jsp/report/monitor.jsp`、`jsp/system/router/` 下的 `api.jsp` 和 `router.jsp`，同步移除 `wizard.xml` 中的两个页面定义。

`SpringMvcRouterController` 继续使用 `system/page/router/config` 和 `service` 中的路由配置与缓存，`ReportFacade` 使用 `task/RouterConfigBuilder` 生成路由报表。`system/page/config/JspFile` 仍引用 `jsp/system/router/routerConfig.jsp`。两个前缀下的请求与预期响应见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Plugin 和 Project 的旧页面层

删除两组旧页面的 14 个 Java 类、`jsp/system/plugin/plugin.jsp`、`jsp/system/project.jsp`、`jsp/system/project/json.jsp` 和两个生成条目。`SpringMvcPluginController` 使用 `jsp/spring/system/plugin/plugin.jsp` 和 `chrome/` 下载资源。配置页继续引用 `project/project.jsp`、`project/projectAdd.jsp`。

`SpringMvcProjectController` 使用 `UpdateStatus` 返回写入结果。更新已有项目时使用数据库主键，写入成功后再更新项目缓存和域名列表。回归测试会同时检查数据库和 Vue 配置页，见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Login 和 Permission 的旧页面层

删除两组旧页面的 14 个 Java 类、`jsp/system/login.jsp`、`jsp/system/permission/` 下的 3 个 JSP 和两个生成条目。`SpringMvcLoginController` 转发至 Vue 登录页，沿用 `system/page/login/service` 和 `spi`。`web.xml` 仍注册 `PermissionFilter`，`SpringMvcPermissionController` 使用 `UserConfigManager`、`ResourceConfigManager` 和 `jsp/spring/system/permission/`。登录与退出、权限表单和 Vue XML 验证见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

配置页加载数据时如果需要重新登录，`ConfigView` 将当前 Vue 页面的路径、查询串和片段写入 `rtnUrl`。权限页使用当前权限操作对应的 Vue 地址。浏览器回归步骤见[Vue 页面直达](CORE_REGRESSION_TESTS.md#vue-页面直达)。

- [x] 删除业务报表和业务配置的旧页面层

删除 `report/page/business` 和 `system/page/business` 下的 14 个旧页面类、`jsp/report/business.jsp` 及两个旧 `business/` 目录下的 6 个 JSP。移除 `wizard.xml` 中的两个 `business` 生成条目和已无页面的 `system` 生成模块。

`SpringMvcBusinessReportController` 使用 `Type` 和 `BusinessGraphCreator` 生成图表，与 `SpringMvcBusinessController` 共用 `BusinessTagConfigManager`。报表和配置表单使用 `jsp/spring/report/` 下的页面。双前缀表单、配置写入和报表回读见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Top 和 Overload 的旧页面层

删除 `report/page/top` 和 `report/page/overload` 下的 14 个旧页面类、`jsp/report/top/` 下的 3 个 JSP、`jsp/report/overload.jsp`、`jsp/report/overload/overload.jsp` 和 `wizard.xml` 中的两个生成条目。

`SpringMvcMigrationServlet` 将 `/r`、`/r/` 和 `/r/top` 分发给 `SpringMvcTopController`。Top 使用 `DomainInfo`、`TransactionReportVisitor`、`ProblemReportVisitor` 和 `TopReportService`，Vue 首页从 `r/top?op=vueData` 读取排名。`SpringMvcOverloadController` 通过 `TableCapacityService` 读取容量统计任务写入的数据。默认入口、异常排名、健康统计和四类容量报表的校验见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Cache 和 Matrix 的旧页面层

删除 `report/page/cache` 和 `report/page/matrix` 下的 14 个旧页面类、两个旧 JSP 目录下的 4 个页面及 `wizard.xml` 中的两个生成条目。`SpringMvcCacheController` 通过 `TransactionReportVistor` 和 `CacheReport` 汇总事务、事件，`SpringMvcMatrixController` 继续使用 `DisplayMatrix` 和 `MatrixReportService`。

Cache 的实时页和历史页通过 `jsp:include` 引入 `cacheContent.jsp`。控制器把列表和排序链接的查询参数放入请求模型，让明细、排序和主机切换保留当前项目与时间范围。回归步骤见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Cross 和 Dependency 的旧页面层

删除 `report/page/cross` 和 `report/page/dependency` 下的 14 个旧页面类、15 个旧 JSP 及 `wizard.xml` 中的两个生成条目。`SpringMvcCrossController` 继续使用 `CrossMethodVisitor` 和 `CrossReportService`。`SpringMvcDependencyController` 复用趋势图与拓扑图服务，Top 和告警仍使用 `TopMetric`、`TopExceptionExclude`。

Cross 方法搜索按所选主机统计，HTML 搜索表单保留主机和自定义时间范围，切换主机时保留方法名。跨项目调用与依赖报表共用三条 RPC 样本，验收步骤见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Heartbeat 和 State 的旧页面层

删除 14 个旧页面类、仅由旧 Handler 调用的 `HistoryGraphs` 和 `report.page.state.StateGraphBuilder`、6 个旧 JSP 及 `wizard.xml` 中的两个生成条目。`SpringMvcHeartbeatController` 复用 `HeartbeatSvgGraph` 和 `HeartbeatDisplayPolicyManager`。`SpringMvcStateController` 使用 `StateBuilder`、`StateDisplay` 和 `home.spring.view.state.StateGraphBuilder`。

State 的历史图表按数据数组长度返回点数。Vue 展开图表、切换主机和排序时保留 `startDate`、`endDate`。两台主机的心跳和状态图表检查见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Alteration 和 Alert 的旧页面层

删除 `report/page/alteration` 和 `report/page/alert` 下的 14 个旧页面类、5 个旧 JSP 及 `wizard.xml` 中的两个生成条目。两个前缀共用 Spring 控制器。变更写入支持省略 `url`，视图模型公开分钟和项目属性供 JSP 读取。回归覆盖临时库写入、有数据的页面渲染和筛选，人工告警通过模拟 `SenderManager` 验证。详见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Statistics 和 Storage 的旧页面层

删除 14 个旧页面类、23 个旧 JSP 和 `wizard.xml` 中的两个生成条目。旧 JSP 包含 `exceptionAlert` 下依赖旧 Statistics 模型的 5 个文件。Spring 控制器继续使用统计服务和任务、存储分组配置、报表过滤与图表转换代码。方法筛选、历史区间、告警与变更时间的验证见[新旧 HTTP 接口兼容性](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Transaction 和 Event 的旧页面层

删除 15 个旧页面类、12 个 JSP 和两条页面生成配置。保留展示、聚合、图表和报表服务，将日期导航测试迁到 Spring 控制器。小时图表和历史图表在主机汇总前按组筛选，列表下钻、排序和图表链接保留所选分组与历史范围。验证见[核心回归测试](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Problem 的旧页面层

删除 10 个旧 Java 类、10 个 JSP 和页面生成配置。将原有 XML 趋势样本迁到 Spring 控制器测试。分组列表、主机选择器及图表使用相同的主机范围，历史切组保留自定义区间和阈值。线程明细和异常样本回归见[核心回归测试](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除 Home 的旧页面层

删除 `report/page/home` 的 7 个类、旧 `home.jsp`、`home.tag` 和标签注册。最后一个 Web 页面生成条目移除后，同步删除 `wizard/webapp` 下的 `wizard.xml` 与 `manifest.xml`。Spring 页面保留项目介绍、版本说明、插件和浏览器监控文档及图片，切换文档时保留报表筛选。两个前缀及诊断操作的验证见[核心回归测试](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 删除系统配置旧页面层和 8 个配置处理器

`SpringMvcConfigController` 接管 `/s/config` 和 `/mvc/s/config` 的 GET、POST。清理 7 个旧页面类、8 个处理器、`BaseProcesser` 和 37 个 JSP。`ConfigHtmlParser` 继续供配置、权限和业务控制器使用。旧 `Action` 的 52 个操作按原处理器分组如下。

| 原处理器 | 操作数 | `op` |
| --- | ---: | --- |
| Global | 16 | `projects`、`projectAdd`、`updateSubmit`、`projectDelete`、`domainGroupConfigs`、`domainGroupConfigUpdate`、`domainGroupConfigDelete`、`domainGroupConfigSubmit`、`routerConfigUpdate`、`alertSenderConfigUpdate`、`storageGroupConfigUpdate`、`serverFilterConfigUpdate`、`serverConfigUpdate`、`allReportConfig`、`sampleConfigUpdate`、`reportReloadConfigUpdate` |
| Dependency | 9 | `topologyGraphNodeConfigList`、`topologyGraphNodeConfigAdd`、`topologyGraphNodeConfigAddSumbit`、`topologyGraphNodeConfigDelete`、`topologyGraphEdgeConfigList`、`topologyGraphEdgeConfigAdd`、`topologyGraphEdgeConfigAddSumbit`、`topologyGraphEdgeConfigDelete`、`topoGraphFormatUpdate` |
| Exception | 8 | `exception`、`exceptionThresholdDelete`、`exceptionThresholdUpdate`、`exceptionThresholdAdd`、`exceptionThresholdUpdateSubmit`、`exceptionExcludeDelete`、`exceptionExcludeAdd`、`exceptionExcludeUpdateSubmit` |
| Heartbeat | 5 | `heartbeatRuleConfigList`、`heartbeatRuleUpdate`、`heartbeatRuleSubmit`、`heartbeatRulDelete`、`displayPolicy` |
| Storage | 4 | `storageRule`、`storageRuleUpdate`、`storageRuleSubmit`、`storageRuleDelete` |
| Transaction | 4 | `transactionRule`、`transactionRuleUpdate`、`transactionRuleSubmit`、`transactionRuleDelete` |
| Event | 4 | `eventRule`、`eventRuleUpdate`、`eventRuleSubmit`、`eventRuleDelete` |
| Alert | 2 | `alertDefaultReceivers`、`alertPolicy` |

保留历史拼写 `heartbeatRulDelete` 和两个 `AddSumbit` 操作，心跳删除也接受 `heartbeatRuleDelete`。`storageRuleSubmit` 与 `storageRuleDelete` 延续空处理器的行为，只返回兼容状态。

在默认权限配置下，匿名访问两个前缀的 52 个普通操作时，GET 和 POST 均返回 302 并跳转登录。匿名 GET `/cat/mvc/s/config?op=vueData` 返回 401 和 JSON 登录地址，匿名 GET `/cat/s/config?op=vueData` 和两个前缀的匿名 POST `op=vueData` 返回 302。已登录时，两个前缀通过 GET、POST 查询 52 个 `vueAction` 及 32 个列表和编辑页均返回 200。

`op=vueData` 按 `vueAction` 加载相应视图。提交或删除后的回读使用列表查询，保留回跳的 `opState`，XML 查询忽略提交内容。写入操作使用验证过的会话向 `t_config_modification` 记录账号、姓名、操作名、目标参数和结果。记录中省略配置正文和登录凭据，记录失败时保留原有操作结果并输出错误日志。验证范围见[核心回归测试](CORE_REGRESSION_TESTS.md#新旧-http-接口兼容性)。

- [x] 清理旧页面公共模型、上下文和导航

`cat-home/src/main/java` 中引用 `org.unidal.web.mvc` 的文件从 8 个降到 0 个。已删除 `AbstractReportModel`、`AbstractReportPayload`、`PayloadNormalizer`、`ReportContext`、`SystemContext`、`ReportPage`、`SystemPage`、`NavigationBar` 和 `UriBuilder`。`cat-core` 中只为旧模型提供依赖的 `ReportModelDependencyProvider` 和 `ReportModelDependencies` 已删除。

`base.tag` 已移除 `navBar` 声明，`app.tld` 已移除 `action`、`uri` 和 `uri2` 函数。Spring 事务报表通过 `jsp/spring/report/common/navbar.jsp` 展示导航。两个入口的导航和 Vue 直达验证见[主路径切换验证](CORE_REGRESSION_TESTS.md#主路径切换验证)。

```bash
rg -n 'org\.unidal\.web\.mvc|ReportModelDependenc|AbstractReport(Model|Payload)|PayloadNormalizer|report\.view\.(NavigationBar|UriBuilder)' cat-home/src/main cat-core/src/main -g '*.java' -g '*.jsp' -g '*.tag' -g '*.tld'
```

- [x] 清理旧 JSP、tag 和 TLD

从 Spring 转发路径和静态、动态 include 反查文档依赖。项目首页、版本说明、插件扩展、浏览器监控入口及其 3 个子文档共 7 个 JSP 已迁至 `jsp/spring/report/home/`。`home.jsp` 使用相对路径加载它们。两个前缀的[核心回归测试](CORE_REGRESSION_TESTS.md#主路径切换验证)核对三个标签页的内容、图片与导航。

删除 108 个旧报表 JSP、54 个旧系统 JSP、10 个 tag 和 `app.tld`、`web-core.tld`、`webres.tld`，移除 `web.xml` 中的 `app.tld` 注册。检查独立 WAR 和启动 JAR 内嵌 WAR，确认 7 个文档片段齐全，旧目录、标签库和两个 Unidal Web JAR 均已移除。

```bash
rg -n 'org\.unidal\.web|www\.unidal\.org/web|/WEB-INF/(app\.tld|tags/|web-core\.tld|webres\.tld)' cat-home/src/main/webapp
```

- [x] 删除 WebRes 初始化逻辑

`ReportContext` 已删除。检查 Java 源码中的 WebRes 引用，预期结果为空。

```bash
rg -n 'org\.unidal\.webres|ResourceRuntime|ResourceTagConfigurator|ResourceTagLibConfigurator' cat-home/src/main/java cat-core/src/main/java
```

### 0.3 可分阶段处理的非阻塞项

- [x] 评估 `org.unidal.cat.message.storage.*` 的本地存储兼容性

`cat-hadoop` 的存储实现和仓库内调用方已迁至 `com.dianping.cat.message.storage`。升级步骤和验证范围见[消息存储兼容性](#8-消息存储兼容性)。

验证命令：

```bash
rg -n 'org\.unidal\.cat\.message\.storage' cat-hadoop/src/main/java cat-home/src/main/java cat-consumer/src/main/java
```

### 0.4 推荐执行顺序

1. 已完成主路径切换。`/r/*` 和 `/s/*` 直接调用 Spring Controller。
2. 已删除旧分发器和模块注册类，页面枚举已解除 `@ModuleMeta` 依赖。
3. 已删除旧页面层、公共模型、上下文、页面枚举和 WebRes 初始化逻辑。
4. 已将首页文档迁入 Spring 目录，删除旧 JSP 和标签库。
5. 已移除两个外部 Web 依赖及旧仓库配置。
6. 已完成全量打包、依赖树检查和核心 URL 回归。

### 0.5 最终验收标准

扫描生产源码和 Maven 配置，预期结果为空。

```bash
rg -n 'org\.unidal\.web|www\.unidal\.org/web|BaseJspViewer|PageHandler|WebResServer|web-framework|unidal\.releases|/WEB-INF/app\.tld' -g 'pom.xml' -g '**/src/main/**'
```

按[核心回归测试](CORE_REGRESSION_TESTS.md#主路径切换验证)准备前端与临时数据库，执行全量验证。

```bash
mvn -B -ntp '-Dmaven.javadoc.skip=true' clean verify
node --test script/core-regression.test.mjs
```

本次验收覆盖 8 个 Maven 模块，Java 测试通过 487 项、跳过 1 项，端到端测试通过 55 个子用例。两份 WAR 中均包含 105 个 JSP 和 63 个依赖 JAR。Edge 在临时端口验证了两个首页入口、浏览器监控标签切换、配置登录回跳和 `/cat/mvc/vue/r/t` 的直达与刷新。

核心 URL 至少回归：

```text
/cat/mvc/r/top?op=view&domain=cat
/cat/mvc/r/t?domain=cat&ip=All&reportType=day&op=view
/cat/mvc/r/p?op=history&domain=cat&ip=All&reportType=day
/cat/mvc/r/e?domain=cat&ip=All&reportType=day&op=view
/cat/mvc/r/h?domain=cat&ip=All&reportType=day&op=view
/cat/mvc/r/matrix?domain=cat
/cat/mvc/r/storage?id=cat&domain=cat&ip=All&type=SQL&op=view
/cat/mvc/s/config?op=projects&domain=cat
/cat/mvc/s/business?op=list&domain=cat
/cat/mvc/s/permission?op=error
```

## 1. 当前结论

主路径和 `/mvc/*` 兼容入口共用 `SpringMvcMigrationServlet` 的路由表。Spring 页面使用 JSTL 及静态资源。`web-framework` 和 `WebResServer` 已从应用依赖中移除。

已确认示例 URL：

```text
/cat/r/t?domain=cat&ip=All&date=2026062600&reportType=day&op=view
/cat/mvc/r/t?domain=cat&ip=All&date=2026062600&reportType=day&op=view
```

执行链路为：

```text
web.xml (/r/*, /mvc/*) -> SpringMvcMigrationServlet -> SpringMvcTransactionController -> jsp/spring/report/transaction/transaction.jsp
```

该请求主链路不依赖 Unidal MVC，且 `transaction.jsp` 及其 include 的 `navbar.jsp`、`reportSidebar.jsp` 只使用 JSTL，没有使用 Unidal JSP taglib。

## 2. 目标状态

最终状态必须满足：

1. 所有 Web 页面和接口都由 Spring Controller 或明确的 Servlet/Filter 处理。
2. 不再需要 `SpringMvcRuntime`、`ReportModule`、`SystemModule`、旧 `PageHandler`、旧 `Payload`、旧 `ViewModel`、旧 `JspViewer`。
3. JSP 不再引用 Unidal taglib：
   - `/WEB-INF/app.tld`
   - `/WEB-INF/web-core.tld`
   - `/WEB-INF/webres.tld`
4. `cat-home` 不再依赖：
   - `org.unidal.framework:web-framework`
   - `org.unidal.webres:WebResServer`
5. 根 POM 中可以删除 Web 层不再需要的 Unidal dependency management。
6. `/r/*`、`/s/*` 的最终对外路径保持可用，或者通过明确兼容跳转切换到新路径。

## 3. 路由覆盖现状

### 3.1 已有 `/mvc` 新链路覆盖

以下旧页面已经有 `/mvc` 新链路：

```text
/r/home
/r/p
/r/t
/r/e
/r/h
/r/m/*
/r/cross
/r/state
/r/top
/r/overload
/r/matrix
/r/model
/r/dependency
/r/cache
/r/statistics
/r/alteration
/r/monitor
/r/alert
/r/storage
/r/business
/s/login
/s/config
/s/plugin
/s/router
/s/project
/s/business
/s/permission
```

### 3.2 旧模块路由覆盖验证

`SpringMvcMigrationServletTest` 在 Servlet 初始化后逐项检查旧模块注册的 20 个报表页、7 个系统页，以及 `/r/model/*`、`/s/launch` 和 8 条页面 POST 路由。测试清单独立于旧模块源码，删除旧页面后仍可用于回归。

### 3.2.1 2026-06-28 复扫基线

以下记录保留 2026-06-28 的扫描结果。

1. 已注册旧页面均已有 `/mvc` 替代入口，当前没有新的“缺少 `/mvc` 对应路由”的注册页面。
2. 生产代码中仍有 147 个文件命中 Web 相关 Unidal 引用。
3. 其中旧 `report/page/*` 和 `system/page/*` 的页面层文件命中 135 个，主要是 `Action/Handler/Model/Payload/JspViewer`。
4. 旧 JSP 总数 308 个，其中 193 个仍引用 Unidal taglib 或 WebRes。
5. 新 Spring 链路中仍有少量过渡性 Unidal 引用，需要在切换主路径前先解耦：
   - `cat-home/src/main/java/com/dianping/cat/home/spring/web/SpringMvcBusinessController.java`
   - `cat-home/src/main/java/com/dianping/cat/home/spring/web/SpringMvcWebResourceInitializer.java`
6. `SpringMvcLogviewController` 已不直接 import Unidal Web，保留旧 logview HTML 内容替换逻辑，不作为 Web MVC 依赖阻塞项。
7. `cat-home/pom.xml` 仍直接依赖 `org.unidal.framework:web-framework` 和 `org.unidal.webres:WebResServer`，根 `pom.xml` 仍保留对应 dependency management。

当时的主路径经过以下旧分发链路。

```text
/r/*、/s/* -> SpringMvcServlet -> SpringMvcRuntime -> org.unidal.web.mvc
```

旧 JSP、taglib 和 WebRes 文件仍在工程中。

### 3.2.2 路由迁移详情

以下页面来自已注册旧路由清单。旧实现中的模块注册文件可在提交 `0e3c520121` 中查阅。

#### `/r/model`

`/r/model/*` 和 `/mvc/r/model/*` 都由 `SpringMvcModelController` 处理，旧页面已删除。

路由状态：

```text
旧页面/API: /cat/r/model/{report}/{domain}/{period}?op=xml
目标新链路: /cat/mvc/r/model/{report}/{domain}/{period}?op=xml
当前状态: SpringMvcMigrationServlet 已注册 /r/model 和 /r/model/*，SpringMvcModelController 已覆盖
```

迁移结果：

1. 该入口本质是 XML/GZIP 接口，不是普通 HTML 页面。
2. 只定义了 `op=xml`，默认也是 `xml`。
3. 路径参数来自新 controller 解析，语义保持为 `{report}/{domain}/{period}`。
4. `report=logview` 时使用 `messageId` 推导时间，其他 report 使用 `period.getStartTime()`。
5. 已复用 `LocalModelService` 服务表，覆盖 `problem/event/transaction/heartbeat/cross/matrix/dependency/top/state/storage/business/logview`。
6. 新 controller 直接写 `application/xml;charset=utf-8`，并保留 `Content-Encoding: gzip` 行为。
7. 已增加 controller 单测，覆盖 service 调用、响应头和 gzip 解压后的 XML 内容。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/model/transaction/cat/current?op=xml
新: http://localhost:8080/cat/mvc/r/model/transaction/cat/current?op=xml
```

#### `/r/matrix`

状态：已完成 `/mvc/r/matrix` 新链路。

路由状态：

```text
旧页面: /cat/r/matrix?domain={domain}&ip=All&date={yyyyMMddHH}&reportType=day&op=view
目标新链路: /cat/mvc/r/matrix?domain={domain}&ip=All&date={yyyyMMddHH}&reportType=day&op=view
当前状态: SpringMvcMigrationServlet 已注册 /r/matrix，SpringMvcMatrixController 已覆盖
```

旧实现入口：

```text
模块注册: cat-home/src/main/java/com/dianping/cat/report/ReportModule.java
旧 Handler: cat-home/src/main/java/com/dianping/cat/report/page/matrix/Handler.java
旧 Payload: cat-home/src/main/java/com/dianping/cat/report/page/matrix/Payload.java
旧 Action: cat-home/src/main/java/com/dianping/cat/report/page/matrix/Action.java
旧 JSP: cat-home/src/main/webapp/jsp/report/matrix/matrix.jsp
旧历史 JSP: cat-home/src/main/webapp/jsp/report/matrix/matrixHistoryReport.jsp
```

迁移结果：

1. 已覆盖 `op=view` 和 `op=history`。
2. `op=view` 走小时报表链路，依赖 `matrixModelService` 查询 `MatrixReport`。
3. `op=history` 走汇总链路，依赖 `MatrixReportService#queryReport(domain, start, end)`。
4. 已迁移 `sort` 参数，并继续通过 `new DisplayMatrix(report).setSortBy(sort)` 构造展示模型。
5. 已新建 `jsp/spring/report/matrix/*`，不再使用 `/WEB-INF/app.tld`、`web-core`、`webres`。
6. 页面内链接、导航和资源引用已统一改成 `${contextPath}/mvc/...` 和普通静态资源引用。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/matrix?domain=cat&ip=All&date=2026062720&reportType=day&op=view
新: http://localhost:8080/cat/mvc/r/matrix?domain=cat&ip=All&date=2026062720&reportType=day&op=view
旧: http://localhost:8080/cat/r/matrix?domain=cat&ip=All&date=2026062700&reportType=day&op=history
新: http://localhost:8080/cat/mvc/r/matrix?domain=cat&ip=All&date=2026062700&reportType=day&op=history
```

#### `/r/cache`

状态：已完成 `/mvc/r/cache` 新链路。

路由状态：

```text
旧页面: /cat/r/cache?domain={domain}&ip=All&date={yyyyMMddHH}&reportType=day&op=view
目标新链路: /cat/mvc/r/cache?domain={domain}&ip=All&date={yyyyMMddHH}&reportType=day&op=view
当前状态: SpringMvcMigrationServlet 已注册 /r/cache，SpringMvcCacheController 已覆盖
```

旧实现入口：

```text
模块注册: cat-home/src/main/java/com/dianping/cat/report/ReportModule.java
旧 Handler: cat-home/src/main/java/com/dianping/cat/report/page/cache/Handler.java
旧 Payload: cat-home/src/main/java/com/dianping/cat/report/page/cache/Payload.java
旧 Action: cat-home/src/main/java/com/dianping/cat/report/page/cache/Action.java
旧小时 JSP: cat-home/src/main/webapp/jsp/report/cache/cache.jsp
旧历史 JSP: cat-home/src/main/webapp/jsp/report/cache/cacheHistory.jsp
```

迁移结果：

1. 已覆盖 `op=view` 和 `op=history`。
2. `op=view` 走小时报表链路，依赖 `transactionModelService` 和 `eventModelService`。
3. `op=history` 走汇总链路，依赖 `TransactionReportService#queryReport` 和 `EventReportService#queryReport`。
4. 已保留 `ip`、`type`、`queryname`、`sort` 参数，继续通过 `TransactionReportVistor` 构造 `CacheReport`。
5. 已新建 `jsp/spring/report/cache/*`，不再使用 `/WEB-INF/app.tld`、`web-core`、`webres`。
6. 页面内链接、导航和资源引用已统一改成 `${contextPath}/mvc/...` 和普通静态资源引用。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/cache?domain=cat&ip=All&date=2026062720&reportType=day&op=view
新: http://localhost:8080/cat/mvc/r/cache?domain=cat&ip=All&date=2026062720&reportType=day&op=view
旧: http://localhost:8080/cat/r/cache?domain=cat&ip=All&date=2026062700&reportType=day&op=history
新: http://localhost:8080/cat/mvc/r/cache?domain=cat&ip=All&date=2026062700&reportType=day&op=history
```

#### `/r/statistics`

`/cat/r/statistics` 和 `/cat/mvc/r/statistics` 的 GET、POST 请求均由 `SpringMvcStatisticsController` 处理。服务历史报表排序时保留自定义日期区间。告警汇总使用 `alterationInfo.ftl` 展示 `changeTime`，精确到秒。

迁移结果：

1. 已覆盖 `op=service/historyService/client/utilization/historyUtilization/jar/heavy/historyHeavy/summary`。
2. 新 controller 不再复用旧 `Payload`、`Model`、`Action`，避免新链路继续绑定 Unidal MVC 类型。
3. 已复用旧统计报表服务：`ServiceReportService`、`ClientReportService`、`UtilizationReportService`、`JarReportService`、`HeavyReportService`、`AlertSummaryExecutor`。
4. 已新建 `jsp/spring/report/statistics/*`，不再使用 `/WEB-INF/app.tld`、`web-core`、`webres`。
5. 页面内导航和表格链接已统一改成 `${contextPath}/mvc/...`。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/statistics?domain=cat&op=service
新: http://localhost:8080/cat/mvc/r/statistics?domain=cat&op=service
旧: http://localhost:8080/cat/r/statistics?domain=cat&op=historyService&reportType=day
新: http://localhost:8080/cat/mvc/r/statistics?domain=cat&op=historyService&reportType=day
旧: http://localhost:8080/cat/r/statistics?domain=cat&op=client
新: http://localhost:8080/cat/mvc/r/statistics?domain=cat&op=client
旧: http://localhost:8080/cat/r/statistics?domain=cat&op=utilization
新: http://localhost:8080/cat/mvc/r/statistics?domain=cat&op=utilization
旧: http://localhost:8080/cat/r/statistics?domain=cat&op=jar
新: http://localhost:8080/cat/mvc/r/statistics?domain=cat&op=jar
旧: http://localhost:8080/cat/r/statistics?domain=cat&op=heavy
新: http://localhost:8080/cat/mvc/r/statistics?domain=cat&op=heavy
旧: http://localhost:8080/cat/r/statistics?domain=cat&op=summary
新: http://localhost:8080/cat/mvc/r/statistics?domain=cat&op=summary
```

#### `/r/storage`

`/cat/r/storage` 和 `/cat/mvc/r/storage` 由 `SpringMvcStorageController` 处理。省略 `operations` 时使用默认方法，传空值时显示全部方法。历史报表在筛选、切换主机和排序时保留自定义日期区间。`hourlyGraphs.jsp` 和 `js/storage.js` 共用图表数据，支持直接访问和行内展开。存储看板读取 `changeTime` 展示变更时间。

迁移结果：

1. 已覆盖 `op=view/history/hourlyGraph/dashboard`。
2. `op=view` 和 `op=hourlyGraph` 走小时报表链路，依赖 `storageModelService` 查询 `StorageReport`。
3. `op=history` 走汇总链路，依赖 `StorageReportService#queryReport(id + "-" + type, start, end)`。
4. `op=dashboard` 复用 `AlertService`、`StorageAlertInfoBuilder`、`StorageGroupConfigManager` 和 `AlterationRepository`。
5. 已保留 `id`、`domain`、`ip`、`type`、`operations`、`sort`、`project`、`minute`、`count` 等参数。
6. 已新建 `jsp/spring/report/storage/*`，不再使用 `/WEB-INF/app.tld`、`web-core`、`webres`。
7. 页面内链接和异步小时图请求已统一改成 `${contextPath}/mvc/...`。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/storage?id=cat&domain=cat&ip=All&type=SQL&date=2026062720&op=view
新: http://localhost:8080/cat/mvc/r/storage?id=cat&domain=cat&ip=All&type=SQL&date=2026062720&op=view
旧: http://localhost:8080/cat/r/storage?id=cat&domain=cat&ip=All&type=SQL&date=2026062700&reportType=day&op=history
新: http://localhost:8080/cat/mvc/r/storage?id=cat&domain=cat&ip=All&type=SQL&date=2026062700&reportType=day&op=history
旧: http://localhost:8080/cat/r/storage?domain=cat&type=SQL&date=2026062720&op=dashboard
新: http://localhost:8080/cat/mvc/r/storage?domain=cat&type=SQL&date=2026062720&op=dashboard
```

#### `/r/monitor`

`SpringMvcMigrationServlet` 将 `/cat/r/monitor` 和 `/cat/mvc/r/monitor` 的 GET、POST 请求交给 `SpringMvcMonitorController`。旧 Handler 没有写入指标的逻辑，Spring 控制器沿用原有响应。`count`、`avg`、`sum`、`batch` 均返回 HTTP 200、`text/html;charset=UTF-8` 和空正文。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/monitor?op=count&timestamp=2026062720&group=test&domain=cat&key=myKey&value=1
新: http://localhost:8080/cat/mvc/r/monitor?op=count&timestamp=2026062720&group=test&domain=cat&key=myKey&value=1
旧: http://localhost:8080/cat/r/monitor?op=batch&batch=test
新: http://localhost:8080/cat/mvc/r/monitor?op=batch&batch=test
```

#### `/r/alteration`

`/cat/r/alteration` 和 `/cat/mvc/r/alteration` 的 GET、POST 请求均由 `SpringMvcAlterationController` 处理。查询结果使用 `jsp/spring/report/alteration/alteration.jsp`。普通变更省略 `url` 时按空字符串保存，页面显示纯文本标题。

迁移结果：

1. 已覆盖 `op=view/insert`。
2. `op=view` 复用 `AlterationRepository#findByDtdh/findByDtdhTypes`，按分钟、项目、变更类型聚合展示。
3. `op=insert` 复用 `AlterationRepository#insert`，保留旧 JSON 文本响应：`{"status":200}`、`{"status":500}`、`{"status":500, "errorMessage":"lack args"}`。
4. 已保留 SQL 类型插入参数兼容逻辑：`domain/hostname/ip` 至少一个存在，缺失字段按旧逻辑补 `N/A`。
5. 已新建 `jsp/spring/report/alteration/*`，不再使用 `/WEB-INF/app.tld`、`web-core`、`webres`。
6. 页面查询链接已统一改成 `${contextPath}/mvc/r/alteration`。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/alteration?op=view&domain=cat
新: http://localhost:8080/cat/mvc/r/alteration?op=view&domain=cat
旧: http://localhost:8080/cat/r/alteration?op=insert&type=workflow&title=deploy&domain=cat&hostname=host-a&alterationDate=2026-06-27%2020:00:01&user=codex&content=done&url=http%253A%252F%252Fexample.com
新: http://localhost:8080/cat/mvc/r/alteration?op=insert&type=workflow&title=deploy&domain=cat&hostname=host-a&alterationDate=2026-06-27%2020:00:01&user=codex&content=done&url=http%253A%252F%252Fexample.com
```

#### `/r/alert`

`/cat/r/alert` 和 `/cat/mvc/r/alert` 的 GET、POST 请求均由 `SpringMvcAlertController` 处理。查询时显式指定 `op=view`，由 `jsp/spring/report/alert/alert.jsp` 渲染。省略 `op` 时默认进入人工告警发送逻辑。

迁移结果：

1. 已覆盖 `op=view`、`op=alert`、`op=insert`。
2. `op=view` 保留 `startTime/endTime/domain/count/alertType/fullScreen` 参数，继续按分钟、项目、告警类型分组。
3. `op=alert` 保留人工发送告警接口，继续调用 `SenderManager#sendAlert`。
4. `op=insert` 保留人工写入告警接口，继续调用 `AlertRepository#insert`。
5. 已保留旧接口 JSON 文本返回，包括缺少 receivers、无效 channel、缺少 domain、写入失败等错误文案。
6. 已新建 `jsp/spring/report/alert/*`，不再使用 `/WEB-INF/app.tld`、`web-core`、`webres`。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/alert?op=view&domain=cat
新: http://localhost:8080/cat/mvc/r/alert?op=view&domain=cat
旧: http://localhost:8080/cat/r/alert?op=insert&domain=cat&alertTime=2026-06-27%2020:00&metric=cpu&content=high
新: http://localhost:8080/cat/mvc/r/alert?op=insert&domain=cat&alertTime=2026-06-27%2020:00&metric=cpu&content=high
```

#### `/r/dependency`

`/cat/r/dependency` 和 `/cat/mvc/r/dependency` 均由 `SpringMvcDependencyController` 处理。

路由状态：

```text
旧页面: /cat/r/dependency?op=lineChart&domain={domain}&date={yyyyMMddHH}&minute={0-59}
目标新链路: /cat/mvc/r/dependency?op=lineChart&domain={domain}&date={yyyyMMddHH}&minute={0-59}
当前状态: SpringMvcMigrationServlet 已注册 /r/dependency，SpringMvcDependencyController 已覆盖
```

迁移结果：

1. 已覆盖 `op=lineChart`、`op=dependencyGraph`、`op=dashboard`。
2. `op=lineChart` 继续查询 `dependencyModelService`，并复用 `LineGraphBuilder` 构造趋势图数据。
3. `op=dependencyGraph` 使用 `TopologyGraphManager#buildTopologyGraph`。控制器设置节点链接，再将报表小时传给 `ExternalInfoBuilder`。它从 Problem 报表汇总异常项目的错误次数，查询失败时保留原有拓扑和节点描述。
4. `op=dashboard` 继续复用 `TopologyGraphManager#buildDependencyDashboard` 和 `TopoGraphFormatConfigManager#buildFormatJson`。
5. 已新建 `jsp/spring/report/dependency/*`，不再使用 `/WEB-INF/app.tld`、`web-core`、`webres`。

验收 URL 示例：

```text
旧: http://localhost:8080/cat/r/dependency?op=lineChart&domain=cat
新: http://localhost:8080/cat/mvc/r/dependency?op=lineChart&domain=cat
旧: http://localhost:8080/cat/r/dependency?op=dependencyGraph&domain=cat
新: http://localhost:8080/cat/mvc/r/dependency?op=dependencyGraph&domain=cat
旧: http://localhost:8080/cat/r/dependency?op=dashboard&domain=cat
新: http://localhost:8080/cat/mvc/r/dependency?op=dashboard&domain=cat
```

### 3.3 枚举存在但模块未注册页面

以下页面在枚举中存在，旧模块从未注册对应的 Handler。清理枚举时需核对外部链接和导航引用。

```text
/r/network
/r/app
/r/browser
/r/server
/r/appstats
/r/crash
/r/applog
/s/web
/s/app
```

## 4. 执行阶段

### 阶段 0：建立迁移基线

状态：已完成。

`SpringMvcMigrationServletTest` 按第 3.2 节的清单检查注册结果。缺少入口时，断言给出请求方法和路径。`script/core-regression.test.mjs` 在真实服务上核对 `/r/t` 和 `/mvc/r/t` 的 HTML 与 JSON 返回值。

### 阶段 1：补齐 `/mvc` 页面和接口

状态：已完成。

目标：所有旧注册页面都有 Spring 新链路。

优先级顺序：

1. `/s/permission`
   - 状态：已完成 `/mvc/s/permission` 新链路。
   - 已覆盖 `op=user/resource/error`。

2. `/r/overload`
   - 状态：已完成 `/mvc/r/overload` 新链路。
   - 已覆盖 `op=view`，复用 `TableCapacityService`，Spring JSP 不再使用 Unidal taglib/WebRes。

3. 报表只读页面：
   - `/r/matrix`
   - `/r/model`
   - `/r/cache`
   - `/r/statistics`
   - `/r/storage`
   - 状态：以上页面均已完成 `/mvc` 新链路。

4. 配置或写操作页面：
   - 状态：`/r/monitor`、`/r/alteration`、`/r/alert`、`/r/dependency` 已完成 `/mvc` 新链路。

执行要求：

1. 每迁移一个页面，新建或扩展 `SpringMvc*Controller`。
2. 页面入口统一注册到 `SpringMvcMigrationServlet`。
3. JSP 优先放在 `jsp/spring/...`，不得继续使用旧 `JspViewer`。
4. 对同一路径下的 `op` 参数逐项核对旧 `Action.java`，不能只迁移默认 `view`。
5. 对写操作必须确认 GET/POST 行为与旧页面一致。

完成标准：

1. 本文档 3.2 的缺失路由全部清空。
2. 所有已注册旧页面都有 `/mvc` 新链路。
3. 关键 `op` 参数有 smoke test 或 controller unit test。

### 阶段 2 已完成主路径 `/r/*` 和 `/s/*` 切换

`web.xml` 中的 3 个过滤器及 11 条过滤器映射沿用原顺序。`/r/t` 和 `/mvc/r/t` 共用 `SpringMvcTransactionController`，支持 HTML 报表及 `op=vueData` JSON。`/r`、`/r/` 默认进入 Top，默认权限配置要求 `/r` 先登录。

`/s` 和 `/s/` 默认进入配置页，并复用 `/s/config` 的权限规则。匿名访问这两个入口或业务列表时，响应从直接显示登录页改为 302 跳转到 Vue 登录页，`rtnUrl` 保留原始地址。业务配置读写都要求有效会话，匿名请求 `op=vueData` 返回 401 JSON。

### 阶段 3：清理 JSP 与 taglib 依赖

目标：页面渲染不再依赖 Unidal JSP/WebRes。

任务：

1. 扫描并替换所有 JSP/tag 文件中的 Unidal taglib：
   - `http://www.unidal.org/web/core`
   - `http://www.unidal.org/webres`
   - `/WEB-INF/app.tld`

2. 替换常见函数：
   - `w:format` -> JSTL `fmt:formatNumber` 或 Java 预格式化字段。
   - `w:size` / `w:length` -> JSTL `fn:length` 或 Controller 预计算。
   - `a:uri` / `a:action` -> Controller 提供 `baseUri`，JSP 拼接 Spring URL。
   - `res:*` -> 静态资源普通 `<link>`、`<script>`、`<img>`。

3. 删除不再使用的 tld：
   - `WEB-INF/app.tld`
   - `WEB-INF/web-core.tld`
   - `WEB-INF/webres.tld`

完成标准：

1. `cat-home/src/main/webapp` 中搜索不到 `org.unidal.web`、`http://www.unidal.org/web`。
2. 所有 Spring JSP 仍能正常渲染。
3. 不再需要 `WebResServer`。

### 阶段 4：删除旧 Unidal MVC 代码

目标：移除 Web MVC runtime 和旧页面模型。

任务：

1. 已删除旧分发器、模块注册类、`ReportContext` 和 `SystemContext`。

2. 删除旧页面组件：
   - `report/page/*/Handler.java`
   - `report/page/*/Payload.java`
   - `report/page/*/Model.java`
   - `report/page/*/JspViewer.java`
   - `system/page/*/Handler.java`
   - `system/page/*/Payload.java`
   - `system/page/*/Model.java`
   - `system/page/*/JspViewer.java`

3. 保留仍被 Spring Controller 复用的纯业务类。
   - 例如 `DisplayNames`、`DisplayTypes`、`TransactionGraphBuilder`、`TransactionMergeHelper` 这类无 Unidal 依赖的 helper 可以继续保留。

完成标准：

1. 生产代码中搜索不到 `org.unidal.web.mvc`。
2. 生产代码中搜索不到 `PageHandler`、`ActionPayload`、`ViewModel`、`BaseJspViewer`。
3. 编译通过。

### 阶段 5：删除 Maven 依赖

目标：从构建层移除 Web 相关 Unidal 依赖。

任务：

1. 从 `cat-home/pom.xml` 删除：
   - `org.unidal.framework:web-framework`
   - `org.unidal.webres:WebResServer`

2. 从根 `pom.xml` 的 dependency management 中删除不再使用的 Web 依赖。

3. 保留非 Web 的 Unidal 依赖，直到对应模块单独完成迁移。
   - 例如 `org.unidal.cat.message.storage.*` 属于消息存储链路，不应混入 Web MVC 删除批次。

完成标准：

1. `mvn -pl cat-home -am test` 通过。
2. `mvn dependency:tree` 中 `cat-home` 不再包含 `web-framework` 和 `WebResServer`。
3. Web 页面 smoke test 通过。

## 5. 每次迁移的标准流程

每迁移一个页面或接口，按以下顺序执行：

1. 读旧入口：
   - `Action.java`
   - `Payload.java`
   - `Handler.java`
   - `Model.java`
   - `JspViewer.java`

2. 列出旧路径和全部 `op`。

3. 新建或扩展 Spring Controller。

4. 新建或改造 `jsp/spring/...` 页面。

5. 注册 `/mvc` 路由。

6. 加测试：
   - 路由存在测试。
   - 默认页面 smoke test。
   - 关键 `op` 行为测试。

7. 扫描确认新路径主链路不引用：
   - `org.unidal.web.mvc`
   - `org.unidal.webres`
   - `BaseJspViewer`
   - `PageHandler`

8. 更新本文档对应清单。

## 6. 禁止事项

1. 不要在缺失页面补齐前删除 `SpringMvcRuntime`。
2. 不要在 JSP taglib 清理前删除 `WebResServer`。
3. 不要把 `org.unidal.cat.message.storage.*` 与 Web MVC 删除混为一谈。
4. 不要只迁移默认 `op=view`，必须检查旧 `Action.java` 的全部 action。
5. 不要让新 Spring JSP 引入 `/WEB-INF/app.tld`、`web-core.tld`、`webres.tld`。

## 7. 客户端启动配置与后续迁移

`lib/java` 的 `ApplicationEnvironment` 在缺少本地配置和可用缓存时，向 `CAT_HOST` 请求 `GET /cat/s/launch?ip=...&env=...&hostname=...`。`/cat/s/launch` 和 `/cat/mvc/s/launch` 共用 `SpringMvcRouterController.launch`，直接返回 UTF-8 XML。客户端从 `config/servers/server` 读取 `ip`、`port` 和 `http-port`，再带应用名请求 `/cat/mvc/s/router?op=properties` 刷新路由。

启动节点来自服务端 `ConfigureManager` 已加载的服务器列表，例如 `${cat.home}/client.xml`。部署时应配置客户端可访问的地址和端口。启动接口按配置顺序返回已启用且地址非空、两个端口均有效的节点，列表为空时返回 HTTP 503。`ip`、`env`、`hostname` 作为客户端信息随请求传入，当前所有客户端共用同一份启动节点列表。

`SpringMvcRequestPath` 统一处理 `/mvc/*`、`/r/*`、`/s/*` 和精确映射。`/mvc/*` 从 `pathInfo` 读取路由，`/r/*` 和 `/s/*` 要把 `servletPath` 与 `pathInfo` 拼起来。分发器、报表模型和 Logview 共用这个结果。权限过滤器仍使用原始请求 URI 和查询串构造 `rtnUrl`，登录成功后只回跳到当前应用内的有效路径。三个登录页均回退至项目列表，避免循环。

## 8. 消息存储兼容性

`cat-hadoop` 的消息存储包已从 `org.unidal.cat.message.storage` 迁至 `com.dianping.cat.message.storage`。直接使用这些公开类型的外部模块须更新导入和全限定类名，重新编译后再部署。本地文件按字段存储，可直接读取旧版数据。

- `DumpAnalyzer` 将消息交给 Spring 管理的存储组件，`SpringBackedBlockWriter` 调用 `LocalBucket.puts`。`dump/yyyyMMdd/HH/` 下的 `.dat` 保存长度和压缩块，`.idx` 的 8 字节地址包含文件偏移和低 24 位的块内偏移。`LocalMessageService` 先查内存，再按消息 ID 从本地桶读取。
- `LocalIndex` 使用 32 KiB 的 `.map` 索引段，每条映射 8 字节。`.token` 以长度和 UTF-8 字节存储词典。`IndexTest` 检查表头、映射原始字节、关闭重开及多 IP 查询。索引加载新表头时归还上一段的 NIO 缓冲区。
- `IndexTest.testMapAndLookupManyIps` 查询已淘汰的段时会触发 `Cat.logEvent`。`MessageSerializer` 分配的 Netty 帧在队满时由 `MessageConveyer` 释放。成功入队后由队列持有，取出后由发送线程持有，交给 Netty 后由通道释放。关闭时队列和发送线程各自清理尚未交出的帧。

[核心回归测试](CORE_REGRESSION_TESTS.md#真实服务验收)在临时实例结束前执行 checkpoint，复用同一存储目录和数据库重启，再按原 ID 检查两条消息。该验证覆盖本地磁盘路径。HDFS、HarFS 及生产备份恢复需要有对应的历史样本和服务。

跨版本验收使用 `be3b5608b7` 构建的 JAR 写入 `orders` 成功和失败样本，完成 checkpoint 后切换到迁移后的 JAR。两个 Logview 路由及 Vue 均可按原 ID 查回消息，第二次重启后历史报表与 SQL 调用链仍可访问。另用旧版 `LocalIndex` 写入 `.map` 和 `.token`，在独立进程中用新版按相同的源 ID 查回目标 ID。

## 9. 小时报表重载与历史下钻

交易和问题报表由分析器在小时结束时执行 `doCheckpoint(true)`，保存本地文件和数据库记录。普通 checkpoint 写入本地文件。重启后的 `ReportReloadTask` 按 `report-reload-config` 读取本地快照。旧版每次重载都插入新表头，历史查询累加同一小时的多条记录，单机样本由 2 次交易、1 次失败变为 4 次交易、2 次失败。

`AbstractReportReloader` 在一个 Spring 事务中按项目、报表名、小时、采集节点 IP 和类型锁定匹配的表头。项目名区分大小写。缺表头时一起写入表头和正文，缺正文时沿用原 ID 补写，完整记录保留原生二进制内容。若同一来源已经有多条表头，可能涉及多个分析线程的分片，任务保留原记录并报告冲突，继续处理其他项目。历史重复数据需要结合原始分片核查。

使用 `2e1416dad9` 自然结算的三条 `orders` 样本进行跨版本验证。重载后交易和问题报表沿用原 ID，正文逐字节相同。汇总为 3 次交易、1 次失败、平均 30 ms。历史问题链接可查回原始 SQL 和中文异常。临时库模拟正文插入失败时，相应的新表头随事务回滚。

[核心回归测试](CORE_REGRESSION_TESTS.md#真实服务验收)复用真实 checkpoint 的文件，在两次重启之间移除一条临时库的测试正文，验证重载补写、汇总和错误链接。

## 10. 客户端路由切换与消息投递

主节点不可达时，旧版客户端会保留一份待重试的地址列表。客户端连上备用节点后，如果新路由同时移除了旧主节点和备用节点，客户端仍会重试旧主节点，消息继续发往旧备用节点。`ClientTransportManagerTest` 在修复前复现了此问题。

`ClientTransportManager` 每次按当前路由的顺序连接，遇到仍可用的当前节点时复用连接，优先节点恢复或新节点接通后关闭旧连接。连接超时后关闭该次尝试，避免迟到的连接加入发送列表。路由临时为空时保留健康连接。

`ClientRouteDeliveryTest` 在本机使用两个临时 TCP 端口和一个 HTTP 路由接口，主动调用 `ServerConfigureSource.refresh` 拉取路由。旧端收到 1 条基准消息后客户端关闭旧连接。新端通过 `CodecHandler` 读出之后的 10 个 ID，逐条核对顺序，并在关闭连接时检查有无多余帧。断线用例等到重连失败后再发 1 条消息，切换到新端后只收到 1 次。连接失败次数统计建连失败和超时，`getOverflowed()` 统计发送队列拒收的帧。

另用打包后的 `cat-client-4.2.0.jar` 通过 `initializeByDomain` 启动客户端，保留默认 60 秒刷新周期。约 60.6 秒后客户端从 `/cat/s/router?op=properties` 取得新地址并建立连接。按测试消息 ID 计，旧端收到 1 条，新端收到 10 条，无重复，连接失败和队列溢出均为 0。

## 11. 线程池复用时的异步链路隔离

`MessageContextTest.testAsyncContext` 使用单线程执行器依次处理 `orders` 和 `inventory`。调用方通过 `Cat.logRemoteCallClient` 生成子 ID，工作线程通过 `Cat.logRemoteCallServer` 恢复链路并设置本次会话标记。测试逐次核对实际投递的根 ID、父 ID、子 ID、会话标记与事件，确认两次任务使用同一线程，并在任务开始和结束时检查事务栈与消息树。

在 `dba202fd95` 上复现了四种残留。普通请求和嵌入式异步任务结束后会话标记仍在，两个请求复用同一个异常对象时第二次漏记，消息处理器抛错后工作线程仍持有旧事务。`DefaultTraceContext` 在投递的 `finally` 中和嵌入式任务出栈时检查事务栈。栈空时重置消息树和异常去重集合，外层事务仍在运行时保留它的链路信息和去重记录。

本轮 `clean verify` 通过 499 项测试，跳过 0 项。另用打包的 `cat-client-4.2.0.jar` 通过本机 TCP 发送 100 组父子调用，再在同一工作线程发送一条独立事件。`CodecHandler` 解码 201 帧，100 个子 ID 各不相同，父子关系与会话标记逐条匹配。每个子调用记录一次同一异常对象，最后一条独立事件的根 ID、父 ID 和会话标记均为空。

## 12. 告警阈值、恢复和再次触发

`DefaultDataChecker` 对交易和事件使用的无基线入口逐条检查窗口长度。只有 1 分钟数据时可以评估 1 分钟规则，3 分钟规则需要等到第 3 个样本。带基线的旧规则按已有成对样本计算，沿用 `AlertConfigTest` 和 `RuleConfigTest` 中的 XML 配置行为。`MaxVal` 排除空样本和非有限值，等于阈值时仍触发。测试用 `Math.nextUp(0.05)` 设置最小可触发值，表示失败率严格大于 5%。

`AlertManagerTest` 加载 `orders` 项目的 Transaction 告警策略，配置告警间隔 5 分钟、恢复等待 2 分钟。测试通过队列消费者和恢复线程使用的单次处理方法推进时间，由本地邮件发送器记录通知，核对应用、类型、去重后的两位收件人及告警入库次数。

| 分钟 | 失败率 | 预期结果 |
| --- | --- | --- |
| 1 至 3 | 5%、6%、6% | 0 条通知。第 1 个窗口等于 5%。 |
| 4 至 5 | 6%、6% | 第 4 分钟首次告警。第 5 分钟抑制重复通知，并更新最近一次触发时间。 |
| 6 至 7 | 1%、1% | 第 7 分钟发出 1 条恢复通知。 |
| 8 至 10 | 6%、6%、6% | 第 10 分钟再次告警。累计 3 条通知，写入 2 条告警记录。 |

发送恢复通知时，如果同一应用和指标出现新告警，按键删除会丢失新记录。测试在发送器回调里复现该时序，修复前收到 3 条通知。`AlertManager` 现在按对象身份原子清理已处理的记录，两个告警各有一次恢复，共 4 条通知。

JDK 25 下 `clean verify` 通过 504 项测试，跳过 0 项。`DefaultDataCheckerTest` 和 `AlertManagerTest` 连续运行 20 轮，260 次检查通过。独立 MariaDB 和打包后的 CAT 服务通过全部 58 个端到端子用例，包含 `/cat/mvc/vue/r/t` 直达、两次应用重启后的调用链读取和小时报表恢复。

## 13. 项目配置权限和重启持久化

`script/core-regression.test.mjs` 在独立 MariaDB 中创建 `permission-orders`，记录项目 ID、负责人和审计记录数。第一次重启时，测试进程使用 `NOP` 登录 `reader` 和 `admin`。临时配置为 `reader` 指定角色 2，项目列表和 Vue 查询要求角色 2，`updateSubmit` 要求角色 3。

匿名和只读用户从 `/cat/s/config` 和 `/cat/mvc/s/config` 提交同一更新，分别跳转登录页和权限错误页。每次拒绝后通过两个入口的 Vue 查询和 `t_project` 核对原负责人 `platform`，`t_config_modification` 增量为 0。管理员通过 MVC 入口更新负责人为“订单团队”，只读会话可立即读到新值。新增的唯一审计记录包含管理员账号、操作名、成功状态、项目 ID 和域名。第二次重启使用 `ADMIN_PWD` 重新登录，按原 ID 核对负责人和审计记录数。

内嵌 Tomcat 支持用 `-Dserver.address` 指定监听地址。测试同时将该属性和 `host.ip` 指向 `127.0.0.1`，让 `BaseCompositeModelService` 查询报表时使用临时 HTTP 服务的监听地址。JDK 25 下 `clean verify` 通过 504 项，跳过 0 项。打包服务通过全部 60 个端到端子用例，覆盖 Vue 直达、两次重启和小时报表重载。

## 14. 客户端过载与写入失败

在 `877896dc05` 上模拟 `writeAndFlush` 同步拒写，发送线程因 `IllegalStateException` 退出。新连接就绪后再发送一帧，测试等待 2 秒超时。

`MessageTransporter` 在通道接收前遇到同步异常时释放该帧并继续处理队列。通道返回 `ChannelFuture` 后由 Netty 负责释放，监听器只记录写入失败。失败帧直接丢弃，等待可写连接期间的待发帧继续保留。写入失败次数由 `getFailedWriteCount()` 统计，队列拒收次数由 `getOverflowed()` 统计。

`MessageTransporterTest` 检查同步异常和异步失败两种时序。异步用例等到新连接成功接收一帧后才让旧连接报告失败，保留一份测试引用检查重复释放。两例均检查发送线程存活、关闭后退出、写入失败 1 次、队列溢出 0 次以及最终引用计数归零。连续执行 20 轮共 40 项通过。

`ClientRouteDeliveryTest` 通过本机 TCP 核对断线时入队的消息和恢复后新发的消息在新端各到达 1 次，关闭连接后读到 EOF。两项路由测试连续执行 5 轮共 10 项通过。JDK 25 下开启 Netty `paranoid` 泄漏检测执行 `clean verify`，506 项测试通过，跳过 0 项。构建日志和测试报告中未发现 `LEAK:` 或 `IllegalReferenceCountException`。

打包服务通过全部 60 个端到端子用例，覆盖 `/cat/mvc/vue/r/t` 直达、项目配置权限、两次重启后的数据读取和历史问题下钻。

## 15. 客户端并发投递统计

`MessagePipelineTest` 让 8 个生产线程同时通过 `MessageConveyer` 各投递 2,048 帧。每帧有 1 至 16 个可读字节，合计 16,384 帧、139,264 字节。所有线程结束后才从队列取出并释放已接收的帧，逐个检查全部输入缓冲区的引用计数归零。

在 `a52f5f231a` 上，队列接收数符合预期，普通 `long` 计数器在并发更新时出现漏计。下表列出一次运行的读数及修复结果。

| 队列容量 | 实际入队 | 生产量（修复前 → 后） | 溢出量（修复前 → 后） | 字节数（修复前 → 后） |
| --- | --- | --- | --- | --- |
| 16,384 | 16,384 | 16,360 → 16,384 | 0 → 0 | 139,067 → 139,264 |
| 64 | 64 | 16,121 → 16,384 | 16,280 → 16,320 | 137,428 → 139,264 |

`DefaultMessageStatistics` 用三个 `LongAdder` 分别累计生产量、拒收量和可读字节数。生产量和字节数包含被队列拒收的帧。三个值按字段独立读取，测试在生产线程全部结束后核对总量，再解析 `StatusInfoCollector` 生成的心跳 XML，检查 `CatUsage` 下的 `Produced`、`Overflowed` 和 `Bytes`。消息管道测试连续运行 20 轮，100 项通过。

JDK 25 下开启 Netty `paranoid` 泄漏检测执行 `clean verify`，508 项测试全部通过，跳过 0 项。构建日志和测试报告中未发现泄漏或重复释放告警。打包服务通过 60 个端到端子用例，包括 Vue 事务页直达、心跳主机切换、配置权限和两次重启后的数据恢复。

下一步验证心跳报表的分钟增量。`HeartbeatSvgGraph.getAddedCount` 仅在前一分钟的值大于 0 时计算增量。前一分钟明确上报 0 和缺失样本时，当前实现都会跳过计算。

1. 为同一主机构造相邻分钟的 `CatUsage` 心跳，核对生产量、首次从 0 增加的溢出量和按 1,048,576 字节换算的 MB 数。
2. 覆盖缺失样本、进程重启后计数器回落和不同主机的隔离，核对旧版 `message` 字段与新版扩展数据的兼容性。
3. 用打包服务验证 `/cat/r/h` 和 `/cat/mvc/r/h` 的 HTML 与 Vue 数据，逐分钟核对图表。
