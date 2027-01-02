# CAT 重构回归测试

每次合并重构前，用同一组输入验证客户端协议、消息接收、报表聚合和原始调用链。若结果发生变化，先对照下表确认是哪项行为改变。只有业务口径或协议明确变更时才更新预期，并保留旧版本样本的兼容性测试。

## 如何运行

在仓库根目录用 PowerShell 执行。CAT 4.4.0-SNAPSHOT 使用 JDK 25 和 Maven 3.9.0 及以上版本，首次检出时先按 [README](../README.md) 构建前端。端到端测试使用 Node.js 内置测试框架和 Windows 版 XAMPP 的 MariaDB 工具，`CAT_TEST_MYSQL_BIN` 指向含 `mysql_install_db.exe`、`mysqld.exe`、`mysql.exe` 的目录。

```powershell
$env:CAT_TEST_MYSQL_BIN = 'D:\Tools\xampp\mysql\bin'
mvn -B -ntp '-Dmaven.javadoc.skip=true' clean verify
if ($LASTEXITCODE -eq 0) { node --test script/core-regression.test.mjs }
```

Node 脚本读取 `cat-boot/target` 下唯一的版本号 JAR，当前为 `cat-boot-4.4.0-SNAPSHOT.jar`。若有服务正在使用 `target` 下的文件，请在独立源码目录构建。核对 Maven 构建成功、跳过项为 0，并确认 60 个端到端子用例全部通过。

跨版本验收时，在 `clean` 前将旧版 JAR 放到构建目录之外，运行测试前将 `CAT_TEST_BASELINE_JAR` 设为该文件的绝对路径。首次启动用旧版写入样本，两次重启均用当前构建，沿用同一临时数据库和数据目录。常规回归前执行 `Remove-Item Env:CAT_TEST_BASELINE_JAR -ErrorAction SilentlyContinue` 清除该变量。

若服务在每小时的第一分钟启动，测试会等到该分钟结束再发送样本。这样上一分钟的 RPC 数据落在当前实例已打开的小时窗口内。

开发时可以按改动范围选择快速测试。第一条命令覆盖客户端路由、异步链路、协议、时间窗口和消息块。第二条命令使用本地记录发送器验证告警，各用例也会随模块的 `AllTests` 执行。

```powershell
mvn -B -ntp -pl cat-core -am '-Dtest=MessagePipelineTest,MessageContextTest,ClientTransportManagerTest,MessageTransporterTest,ClientRouteDeliveryTest,CodecCompatibilityTest,RealtimeConsumerTest,MessageBlockTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
mvn -B -ntp -pl cat-alarm -am '-Dtest=DefaultDataCheckerTest,AlertManagerTest,RuleTypeTest,SenderManagerTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
```

## 字段命名重构

在仓库根目录使用 JDK 25 执行源码检查。涉及 Java 文件或检查工作流的推送和拉取请求会触发 `Java field naming`，也可手动触发。

```powershell
& "$env:JAVA_HOME\bin\java.exe" script/CheckFieldMigration.java lint
```

`lint` 直接解析 `cat-*/src`、`lib/java/src` 和 `integration` 中的 Java 声明，覆盖生产代码、测试和接入示例。普通字段使用小驼峰，常量允许大写下划线。字段和 Lombok `@Accessors` 前缀配置均禁止使用 `m_`、`s_`。为兼容已发布的独立客户端，保留 `MetricTagAggregator.MAX_KEY_SIZE` 这个可写字段。检查失败时输出文件、行号和原因。

检查编译后的 API 时，改名前先构建待迁移模块，记录字段和 API 基线。改名后重新构建相同模块，再执行对比。基线文件放在 `target` 之外，供两次构建共用。

```powershell
$baseline = Join-Path $env:TEMP 'cat-field-baseline.txt'
# 改名前，在构建成功后执行
& "$env:JAVA_HOME\bin\java.exe" script/CheckFieldMigration.java snapshot $baseline cat-alarm cat-home
# 改名后，在 clean verify 成功后执行
& "$env:JAVA_HOME\bin\java.exe" script/CheckFieldMigration.java check $baseline cat-alarm cat-home
```

检查器按类和字段名识别新增的 `m_`、`s_` 前缀及非小驼峰字段，并比较 `public`、`protected` 字段、构造器和方法的修饰符、描述符及泛型签名。新增命名问题或 API 差异会导致检查失败。Lombok 生成的访问器参与对比。`AlertFieldContractTest`、`AlertEntityTest` 和 `ReportJsonTest` 随 `AllTests` 验证告警窗口、配置替换、摘要分组、链式调用及 JSON 键名。

## 已自动化的行为

| 测试入口 | 输入与检查点 |
| --- | --- |
| `MessagePipelineTest` | Java 客户端序列化带中文的 Cache 事件，验证 4 字节帧长和 NT1 逐字节内容。 |
| `MessageContextTest` | 同一工作线程依次恢复两个 RPC 请求，核对根、父、子 ID 与会话标记。分别验证嵌入式和独立异步任务、跨请求的异常去重，以及投递抛错后的清理。嵌套任务结束时保留外层事务状态。 |
| `MessagePipelineTest`、`ClientTransportManagerTest` | 填满单槽队列并检查第二帧的引用计数归零、第一帧仍可读取。断连关闭时分别检查待发帧和队列中剩余帧的释放。 |
| `MessagePipelineTest` | 8 个线程共投递 16,384 帧，分别使用 16,384 和 64 个队列位置。检查入队量加拒收量等于生产量、累计字节数为 139,264、每个缓冲区最终释放，并解析心跳 XML 核对 `CatUsage` 中的三项累计值。 |
| `MessageTransporterTest` | 分别模拟通道同步拒写和旧连接延迟报告失败。验证失败帧只释放一次，发送线程可在新连接投递下一帧，关闭时正常退出。每例产生 2 帧，写入失败 1 次，队列溢出 0 次，新连接收到 1 帧。 |
| `ClientTransportManagerTest` | 主节点不可达时连接备用节点，恢复后切回。替换整组路由时，验证客户端从旧备用节点切换到新节点。 |
| `ClientRouteDeliveryTest` | 从本机 HTTP 接口刷新路由。旧端只收到基准消息，新端按顺序收到 10 个不同 ID，连接失败和队列溢出均为 0。另模拟断线，核对断线时入队的消息和恢复后新发的消息在新端各收到 1 次，连接失败至少 1 次，写入失败和队列溢出均为 0。 |
| `IndexTest` | 固定 `.map` 表头、跨段位置和 8 字节映射，关闭并重建索引及词典管理器，按原消息 ID 验证目标 ID。 |
| `CodecCompatibilityTest` | 用固定 PT1、NT1 报文还原失败的 `/orders/101`。验证父子及根 ID、GMT+8 时间、URL 归一化、30123 微秒耗时、异常和转义数据。 |
| `CodecCompatibilityTest` | NM1 同包解出两项指标，SUM 为 2 次共 12.5，DURATION 为 3 次共 350。有效截断标记把根耗时补到 120 ms，子 SQL 保留 3123 微秒。无效标记保留原耗时。 |
| `RealtimeConsumerTest` | 两个相邻小时在整点交接。整点前 1 ms 属于上一小时，整点及以后属于新小时。给定 3 分钟宽限期，提前开启和延迟关闭各触发一次。 |
| `MessageBlockTest` | 向已有 GZIP 数据和索引追加 Snappy 块。关闭后重新打开，按 3、1、2、0 的顺序读取，逐字节核对中文、多行内容和索引偏移。 |
| `DefaultDataCheckerTest` | 分别检查 1 分钟和 3 分钟规则。无基线的交易和事件规则只检查完整窗口，带基线的旧规则继续使用已有的成对样本。`MaxVal` 包含等号，测试用 `Math.nextUp(0.05)` 表达严格大于 5%，并检查等值、非数值和无穷值。 |
| `AlertManagerTest` | 对 `orders` 的失败率依次输入 5%、6%、6%、6%、6%、1%、1%、6%、6%、6%。配置 5 分钟告警间隔和 2 分钟恢复等待。第 4、10 分钟各告警一次，第 7 分钟恢复一次。逐条核对应用、类型、去重后的邮件收件人，并检查发送恢复通知期间到达的新告警仍能独立恢复。 |

## 真实服务验收

`script/core-test-server.mjs` 在系统临时目录初始化独立 MariaDB，核对 `@@datadir` 后导入 `script/CatApplication.sql`，为数据库、HTTP 和 TCP 分配临时端口。测试单独设置 `cat.home` 和 Tomcat 目录。成功后清理临时目录，失败时输出目录路径，检查 `mariadb.log`、`boot.log`、`restart-1.log`、`restart-2.log` 和 `logs/`。`/cat/mvc/health` 返回 `UP` 只表示可以开始发包。

测试进程通过 `-Dserver.address=127.0.0.1` 限定内嵌 Tomcat 的 HTTP 监听地址，并通过 `-Dhost.ip=127.0.0.1` 让 CAT 的报表查询指向同一地址。首次启动和第二次重启使用 `ADMIN_PWD`。第一次重启使用 `NOP` 登录测试账号，由临时库中的 `user-config` 和 `resource-config` 控制项目读写权限。

`script/core-regression.test.mjs` 在同一 TCP 连接上发送下列 PT1 数据。首帧长度分两次写入，随后合并发送剩余内容、空帧、未知协议 `XYZ` 及其余正常帧。前四条请求都带成功的 `SQL/findOrder`（3 ms）和 `Cache/lookup`。第五条包含两次 `Cache.Redis/cart:get`（1 ms 和 3 ms）、一次 `Cache.Redis/cart:missed` 事件和一次 `SQL/readCart`（6 ms）。第六至八条用上一分钟的时间戳上报 `PigeonCall`，通过 `PigeonCall.app` 和 `PigeonCall.server` 指明目标为 `inventory` 的 `10.0.0.8:8080`。

第九和第十条是 `fulfillment` 的两台主机发出的心跳。两条消息均携带 Java 版本、用户名和 `FrameworkThread` 分组下的 `HttpThread` 线程数。

第 11 至 13 条是 `storeapp` 上报的 SQL 事务。`SQL.Database` 事件携带 `jdbc:mysql://10.1.2.3:3306/shop`，`SQL.Method` 区分操作。该地址作为报文中的样本数据，由 Storage 分析器解析。

前 50 个子用例完成后，脚本再从第二台主机上报两条失败订单，用于对比两个主机分组的异常数和消息 ID。

| 序号 | 应用 | IP | URL、方法或心跳指标 | 耗时 | 结果 |
| --- | --- | --- | --- | ---: | --- |
| 1 | orders | 127.0.0.1 | /orders/101 | 10 ms | 成功 |
| 2 | orders | 127.0.0.1 | /orders/102 | 30 ms | 失败，携带 `Exception/OrderException` |
| 3 | orders | 127.0.0.2 | /orders/103 | 50 ms | 成功 |
| 4 | billing | 127.0.0.1 | /orders/104 | 90 ms | 成功 |
| 5 | checkout | 127.0.0.1 | /checkout/confirm | 20 ms | 成功，缓存命中率 50% |
| 6 | storefront | 127.0.0.1 | Inventory.reserve | 10 ms | 成功 |
| 7 | storefront | 127.0.0.1 | Inventory.reserve | 30 ms | 失败 |
| 8 | storefront | 127.0.0.2 | Inventory.reserve | 50 ms | 成功 |
| 9 | fulfillment | 127.0.0.1 | HttpThread | — | worker-1，12 个线程 |
| 10 | fulfillment | 127.0.0.2 | HttpThread | — | worker-2，35 个线程 |
| 11 | storeapp | 127.0.0.1 | select | 4 ms | 成功 |
| 12 | storeapp | 127.0.0.1 | update | 20 ms | 失败 |
| 13 | storeapp | 127.0.0.1 | replace | 8 ms | 成功 |
| 14 | orders | 127.0.0.2 | /orders/114 | 50 ms | 失败，OrderException |
| 15 | orders | 127.0.0.2 | /orders/115 | 80 ms | 失败，OrderException |

通过 `/cat/mvc/r/` 下的 `op=vueData` 接口核验以下结果。轮询只重试查询，一批样本只发送一次。

1. **Transaction** `t` 中 `orders` 第一台主机只有一个 URL 明细 `/orders/{num}`。总数 2，失败 1，`failPercent=0.5`，最小、平均、最大分别为 10、20、30 ms，样本链接指向第 2 条。
2. **筛选与隔离** 第二台主机 1 次、平均 50 ms。`orders` 选择 `All` 后 3 次、失败 1 次、平均 30 ms。`billing` 仅 1 次、平均 90 ms，两个单独的成功样本均无失败。
3. **子事务和 Event** 第一台主机 SQL 2 次、平均 3 ms，`e` 中 Cache 2 次，均成功。`OrderException` 1 次、失败 1 次，链接指向第 2 条。
4. **Problem** `p` 中 `URL` 和 `error` 各有 1 次，状态分别是 `/orders/{num}` 和 `OrderException`，两个明细都包含第 2 条消息 ID。
5. **Logview** `m/{messageId}` 能分别读回成功和失败请求，均包含 SQL。失败链带中文异常标记和 `request-2`，成功链带 `request-1` 且没有失败链内容。
6. **重启回读** 脚本请求临时服务的 `/cat/mvc/r/home?op=checkpoint`，等待 TCP 接收关闭并完成落盘。停止该 Java 进程后复用数据库和存储目录启动新进程。健康检查通过后，按原 ID 复查成功和失败两条消息，验证 `/cat/r/m/` 和 `/cat/mvc/r/m/` 中的 SQL、中文异常及请求隔离。
7. **小时重载** 将临时实例的 checkpoint 报表目录复制到三小时前的目录，保留原消息 ID。通过 `report-reload-config` 配置该小时的 transaction 和 problem，重启后等待首个分钟边界执行重载。核对报表 ID、正文和交易汇总。在临时库移除问题报表正文，第二次重启后核对两条记录的 ID 和全部正文字节。每次等待重载的超时为 90 秒。
8. **历史下钻** 第 14、15 条样本加入后，`orders` 汇总为 5 次、3 次失败、平均 44 ms，第一台主机仍为 2 次、1 次失败、平均 20 ms。通过两个路径前缀查询第一台主机的历史 Problem，从 `OrderException` 唯一链接进入 Logview，核对第 2 条 ID、`findOrder` 和 `failed-order-订单-2`。

### Vue 页面直达

直接请求 `/cat/mvc/vue/r/t`、`/cat/mvc/vue/r/home` 和 `/cat/mvc/vue/r/m/{messageId}`，其中 `messageId` 取第 2 条失败消息。三个请求均应返回 HTTP 200，响应正文与打包的 `/cat/assets/vue/index.html` 一致，并包含 Vue 挂载点 `id="app"`。

浏览器验收时，直接打开并刷新 `/cat/mvc/vue/r/t`，核对脚本、样式和 `op=vueData` 请求均成功。选中 `orders`、`127.0.0.1` 和 `URL` 后，从 `/orders/{num}` 行点击 `Log View`，核对地址中的失败消息 ID 和页面里的 `findOrder`、`failed-order-订单-2`。

在项目列表退出后重新登录，核对浏览器已清除原 `ct`，登录表单的 `rtnUrl` 指向原 Vue 页面，登录后地址栏查询参数完整且项目列表可见。`cat-home/frontend/tests/backend-navigation.spec.ts` 中的“配置接口会话过期后重新登录返回原 Vue 页面”用例模拟 `vueData` 接口返回 401。在已配置测试服务与管理员账号的 `cat-home/frontend` 目录执行 `npm run test:backend:navigation -- --grep 配置接口会话过期`。

在独立测试库中选择一个测试项目，从 `/cat/mvc/vue/s/config?op=businessCustomAdd&domain=项目名` 新增自定义指标，提交后核对业务配置列表的指标 ID 和标题。打开 `/cat/mvc/vue/r/business?type=domain&name=项目名&timeRange=1` 并刷新，核对图表标题和所选项目。

### 新旧 HTTP 接口兼容性

同一个实例和同一批消息通过 `/cat/` 与 `/cat/mvc/` 前缀验证以下 48 个场景。测试库的 `routerConfig` 和测试服务的 `client.xml` 使用同一个临时 TCP 端口。测试脚本为 CAT 子进程设置 `CAT_AUTH_TYPE=ADMIN_PWD` 和随机的 `CAT_ADMIN_PWD`。认证配置按 JVM 系统属性、环境变量、默认值的顺序读取。

| 场景 | 预期行为 |
| --- | --- |
| `r/model/transaction` | 返回 gzip XML。IP、类型和名称过滤后只返回目标主机的 URL 明细，共 2 次、失败 1 次。指定范围之外的分钟明细被过滤。 |
| `r/t`、`r/m/{messageId}` 和 `r/model/logview` | 报表包含归一化 URL 和失败 ID。Logview 默认返回完整 HTML，`header=no` 返回片段。完整页面、片段和远程 gzip XML 都包含同一条失败链的中文异常和 SQL，排除成功样本。 |
| `r/t?op=vueData` | 携带已有 Cookie 请求 `orders` 的 URL 明细。两条路径都返回 JSON，计数为 2，失败 ID 指向第 2 条，并写入路径为 `/cat` 的 `CAT_DOMAINS=orders`。 |
| `s/business` 和 `s/permission?op=error` | 匿名提交 `addSubmit` 跳转登录，`vueData` 返回 401 和带原始地址的登录链接。权限错误页显示中文提示。 |
| `s/business?op=list` 和 `s/login` | 匿名访问业务列表得到登录地址。使用临时密码提交登录表单，核对 302 的回跳地址，携带会话 Cookie 访问原地址，确认业务列表正常渲染。 |
| `s/business` 配置表单 | 登录后通过 `add`、`customAdd`、`tagConfig` 和 `alertRuleAdd` 检查指标标题、公式、标签内容和告警指标类型字段。 |
| `s/business` 写入及 `r/business` 报表 | 从 `/cat/s/business` 新增 `orders` 的 `paid` 指标和 `paidCustom` 公式，再从 `/cat/mvc/s/business` 修改标题。每次核对成功回跳、临时库 `t_business_config` 中的 XML、Vue 列表和编辑表单。HTML 和 Vue 报表均包含对应的 COUNT 和 AVG 图表，Vue 返回最新标题及 60 秒步长。 |
| `s/login` 和 `s/login?op=logout` | GET 返回打包的 Vue 入口。表单缺少账号和密码时跳转到 Vue 登录页，保留完整 `rtnUrl`，返回 `biz.login` 错误且不签发 `ct`。登录后退出，核对重定向至 Vue 项目列表和 `ct` 的 `Max-Age=0`、`Path=/`。 |
| `s/permission` | 登录后读取 `user`、`resource` 表单并核对提交地址，`vueData` 返回对应的 XML 根元素、操作名和上下文路径。POST `op=error` 显示中文权限提示。 |
| 模块默认入口 | `/cat/mvc`、`/cat/mvc/` 和 `/cat/mvc/health` 都返回 `UP`。默认权限配置下，`/cat/r` 跳转登录，登录后回到原地址显示 Top。`/cat/r/`、`/cat/mvc/r` 和 `/cat/mvc/r/` 直接打开 Top。两个前缀的 `s` 和 `s/` 均检查配置页权限，匿名 GET、POST 跳转登录并保留原地址。 |
| `r/home` 文档导航 | 通过项目首页、版本说明、插件扩展和浏览器监控链接切换文档。检查浏览器使用说明、接口文档和前端 JS 告警三个子文档。核对选中项、含空格和 `&` 的项目名、主机、日期、报表类型、Top 与插件链接及文档图片。 |
| `r/home` 诊断操作 | 默认显示项目首页。指定未知文档时回到首页，`op=threadDump` 显示线程列表，返回事务页使用 `op=view`。`SpringMvcHomeControllerTest` 用模拟方法验证 `checkpoint`，避免中断测试实例的 TCP 接收。 |
| `r/top` | 以失败订单所在分钟查询，`api` 和 `vueData` 均显示 `orders` 的 1 次 `OrderException`，HTML 含异常和对应的 Problem 链接。`health` 中第一台主机 URL 总数 2、失败 1、总耗时 40 ms、平均 20 ms，异常数为 1。 |
| `r/cache` | `Cache.Redis` 汇总和 `cart` 明细均显示读取 2 次、未命中 1 次、命中率 50%、均值 2 ms。沿汇总页链接进入明细，核对排序和切换主机时的项目、日期及类型，按不存在的名称筛选得到空表。 |
| `r/matrix` | `/checkout/confirm` 总耗时 20 ms。SQL 调用 1 次占 30%，缓存调用 2 次占 20%。样本链接指向第 5 条消息，Logview 包含 `cart:missed` 和 `readCart`。 |
| Cache 和 Matrix 历史与空数据 | 从 `20250201` 查到 `20250203`，显示截至 2 月 2 日 23:59:59 的范围。Cache 排序链接保留自定义起止日期。历史空表和空项目都没有实时样本。 |
| `r/cross` 项目与明细 | 从 `inventory` 进入 `10.0.0.8:8080` 和 `Inventory.reserve`，核对项目、日期、IP 和远端地址。按不存在的方法筛选为空，三个历史视图均显示指定区间。 |
| `r/cross` 方法搜索 | HTML 和 Vue 查询 `reserve`，第一台主机有 2 次、失败 1 次、平均 20 ms。Vue 查第二台为 1 次成功、50 ms，查 `All` 为 3 次、失败 1 次、平均 30 ms。切换主机保留方法名。 |
| `r/dependency` | 调用方 `storefront` 和服务方 `inventory` 的趋势图在样本分钟均为 3 次、1 次错误、平均 30 ms。空项目的拓扑图和看板保留分钟导航，图中没有关联项目。`SpringMvcDependencyControllerTest` 用模拟节点核对跳转链接，并检查异常项目的错误名转义与次数。 |
| `r/t` 和 `r/e` 分组下钻 | 临时库的 `domainGroup` 将 `orders` 两台主机分别分配到 `primary` 和 `secondary`。按类型下钻、排序后分别有 2 条和 1 条请求。主组 URL 平均 20 ms，失败事务和 OrderException 都指向同一条失败链。 |
| `r/t` 和 `r/e` 小时图表 | 依次查询主组、第二组、全部主机。HTML 主机分布和 Vue 分钟图表分别包含 2、1、3 次请求，URL 平均耗时为 20、50、30 ms，失败数为 1、0、1。 |
| `r/t` 和 `r/e` 历史图表 | 普通和分组报表都保留 2025 年 2 月 1 日至 3 日的左闭右开区间。图表覆盖 2880 分钟，空趋势的数值数组为空。 |
| `r/h` 实时心跳 | `All` 默认展示第一台主机。切换至第二台后，HTML 和 Vue 显示对应的用户名。检查 SVG 柱的位置和 Vue 曲线中样本分钟的线程数，分别为 12 和 35。 |
| `r/h` 历史心跳 | `history` 和 Vue 的历史范围从 2025 年 2 月 1 日到 2 日，空报表不显示实时样本。`historyPart` 请求 `type=extension` 和 `extensionType=FrameworkThread`，图表数组为空，数量为 0。 |
| `r/state` 实时状态 | `fulfillment` 列出两台主机。`graph` 和 `vueGraphData` 支持 `fulfillment:total`，每分钟一个点，共 60 个点。HTML 选择 `All` 时另有分布图，单机仅有趋势图。 |
| `r/state` 历史状态 | `historyGraph` 和 `vueGraphData` 的时间轴与数值数组一致。单日按小时返回 24 个点，两天按日返回 2 个点。浏览器展开图表、切换主机或排序时核对自定义起止日期。 |
| `r/alteration` | 通过 GET 写入省略 `url` 的 `workflow` 记录，通过 POST 表单写入带编码链接的 `lazyman` 记录。两个入口都能按分钟显示中文详情，核对标题、解码后的链接、主机、项目、时间及单选和多选类型筛选。缺少主机名返回 `lack args`，`t_alteration` 中只有两条有效记录。 |
| `r/alert` | 通过 GET 和 POST 写入同一分钟的两条告警，核对 `t_alert` 的默认分类 `zabbix`、级别 `warning` 及自定义值。两个入口显式使用 `op=view`，核对分类多选、项目、时间和空结果。缺少项目返回 `lack domain`，记录总数仍为 2。 |
| `r/statistics` 报表 | 检查服务、容量和 Heavy 的小时及两日历史页面，按失败数排序后仍显示原区间。另检查客户端报表日期和 Jar 列名。 |
| `r/statistics?op=summary` | 写入 `delivery` 项目变更，POST 查询汇总，收件人留空。核对变更类型、中文标题、主机和精确到秒的时间，排除其他项目和模板错误。 |
| `r/storage` 小时数据和图表 | 省略 `operations` 时只显示默认 SQL 方法，传空值时包含 `replace`。单选 `update` 后，核对表格和四张图在样本分钟的操作量 1、错误量 1、平均耗时 20 ms 和长响应数 0。浏览器展开项目行检查四张折线图，展开汇总行另检查错误分布图。 |
| `r/storage?op=history` | 按项目名排序后，仍查询 `shop` 的 `select;update`，日期覆盖 2025 年 2 月 1 日和 2 日。 |
| `r/storage?op=dashboard` | 选择 10:05 结束的 5 分钟，核对 10:02:11 的 SQL 变更和归入 10:03 的告警详情。切换到 10:10 结束的 5 分钟后，五列都显示访问正常。 |
| `r/overload` | 在临时库写入小时、天、周、月报表和各自的 `t_overload` 记录。开始和结束时间均等于样本时间时返回四行，核对类型顺序、报表名、项目、IP、大小和显示开关。查询起点晚一分钟时返回空表。 |
| `s/config?op=projects` | 匿名 GET 和 POST 返回 302，`rtnUrl` 保留中文、空格、加号、`&` 和斜杠。匿名提交项目时数据库保持为空，`/cat/mvc/s/config?op=vueData` 在未登录时返回 401 和登录地址。 |
| `s/config` 配置页面 | 以管理员访问两个前缀的 32 个列表和编辑页，检查 HTML、`vueData` 操作名和上下文。未知 `op` 返回 405，查询后修改记录表为空。 |
| `s/config` 项目增改删 | 从 `/cat/s/config` 新建项目，换 `/cat/mvc/s/config` 修改负责人，核对回跳状态、中文姓名及数据库主键。用 `vueData` 回读 `updateSubmit` 和 `projectDelete`，检查项目仍在。正式删除后核对项目列表和 3 条管理员操作记录。 |
| `s/config` 项目权限与持久化 | 在两个入口对 `permission-orders` 提交 `updateSubmit`。匿名请求跳转登录，`reader` 能读取项目，提交时跳转权限错误页。每次拒绝后核对 Vue、项目行和审计记录数。管理员提交一次，负责人由 `platform` 更新为 `订单团队`，只增加一条带项目 ID、域名和成功状态的管理员记录。刷新并重启 CAT 后，核对原 ID、负责人和记录数。 |
| `routerConfigUpdate` | 修改临时路由的服务组标题，从另一前缀恢复原 XML。核对 HTML、Vue、`t_config` 和修改记录，错误 XML 返回失败，原配置仍可读取。 |
| `serverConfigUpdate` | 添加测试属性并恢复原值，按两个前缀核对成功和失败的写入。`vueData` 携带另一份 XML 时只读取当前内容，修改记录省略 XML 正文。 |
| `s/plugin` 和 `s/plugin/chrome` | 默认配置下匿名可打开插件页。核对新旧下载链接、CRX 文件头、源码 ZIP 中的文件名和生产、测试服务器映射。`op=doc` 请求缺失的 PDF 返回 404，非 PDF 文件名返回 400。 |
| `s/project` | 管理员从 `/cat/s/project` 新增 `regression-project`，再经 `/cat/mvc/s/project` 修改负责人。两次 `projectUpdate` 后都从临时库的 `t_project` 核对同一个主键、负责人和 CMDB 域名。默认操作和 `domains` 都包含该项目，登录后的 `s/config?op=vueData&vueAction=projects` 显示一致的记录。 |
| `r/monitor` | 两个前缀分别用 GET 查询串和 POST 表单提交 `count`、`avg`、`sum`、`batch`。16 种组合均返回 HTTP 200、`text/html;charset=UTF-8` 和空正文。 |
| `s/launch` | 按 `lib/java` 的请求参数获取 XML，核对服务器地址和本次实例的 TCP、HTTP 端口。`/cat/mvc` 根路径仍返回健康状态。 |
| `s/router` | 省略 `op` 和指定 `api` 都返回本次实例的上报地址。测试库没有路由日报时，`model` 返回空正文。`properties` 和 `json` 返回客户端使用的 `{key=value, ...}` 配置，核对路由、采样、阻断和事务类型。 |
| `r/p` 分组统计 | `primary` 和 `secondary` 的 URL 失败数与 OrderException 次数分别为 1 和 2。核对 HTML 和 Vue 样本 ID，事务失败率分别为 1/2 和 2/3，切回全部主机后异常数为 3。 |
| `r/p` 分钟图表 | 从状态链接打开 `groupGraphs`，检查阈值和分组，核对 HTML 与 Vue 的分钟数据和主机分布。所有主机合计 3 次，指定第二台主机为 2 次。 |
| `r/p` 线程明细 | 从 `main` 线程组进入线程和分钟详情，核对第 2 条消息 ID 及 Logview 中文异常，检查相邻分钟排除该样本。 |
| `r/p` 历史报表 | 自定义 2025 年 2 月 1 日至 3 日的左闭右开区间，切换分组后保留起止日期和阈值，普通与分组历史图表都有 2880 分钟的空时间轴。 |

`SpringMvcRouterControllerTest` 用 `ClientConfigHelper` 回读启动 XML，验证节点顺序、端口、禁用节点过滤，以及没有可用节点时的 HTTP 503 响应。

`SpringMvcAlertControllerTest` 用模拟 `SenderManager` 覆盖 `op=alert`，核对邮件和短信通道、组别、类型、标题、内容、收件人列表及发送失败响应。浏览器验收时在临时库中打开 `r/alteration?op=view` 和 `r/alert?op=view`，选择包含样本的时间范围，点击项目名检查详情弹窗，切换类型后重新查询。

### 主路径切换验证

浏览器从 `/cat/mvc/vue/s/config?op=projectAdd&domain=orders` 登录回跳，新增项目、更新负责人并刷新。依次提交路由配置和服务器配置原有的 XML，检查成功提示及刷新后的内容。

`script/core-regression.test.mjs` 检查 `/cat/r/t` 和 `/cat/mvc/r/t` 的导航按钮及配置、文档链接。浏览器从两个入口依次点击 Documents、Application、Configs，确认打开项目介绍、事务报表和项目配置页。在配置页搜索刚创建的项目，核对负责人是否与更新后的值一致。

浏览器分别打开 `/cat/r/home` 和 `/cat/mvc/r/home`，从项目首页进入系统报错大盘，切换版本说明、插件扩展和浏览器监控，在浏览器监控页逐一切换 web 访问、接口文档和 JS 告警配置。点击 Application 回到事务页。打开 `/cat/mvc/vue/r/home`，确认 Application 返回 `/cat/mvc/vue/r/t`。

`SpringMvcTransactionControllerTest` 覆盖小时导航、完整日、周六起算的周报和闰月翻页。浏览器直达并刷新 `/cat/mvc/vue/r/t`，在事务和事件页依次选择分组、下钻类型、展开名称图表，检查主机分布。由失败样本打开 Logview，并从首页排名进入 Problem 核对异常。

`SpringMvcProblemControllerTest` 用 XML 样本验证指定主机和状态连续 7 天每天 45 次异常。浏览器打开 `/cat/mvc/vue/r/p`，切换分组并展开状态图，选定单台主机后从 Threads Details 进入线程组和分钟详情，点击样本确认 Logview 中的消息 ID、中文异常及 SQL。

`SpringMvcMigrationServletTest`、`SpringMvcModelControllerTest` 和 `SpringMvcLogviewControllerTest` 分别覆盖 Servlet 路径拆分、报表域名与周期、HTML 和 Vue 消息 ID。`SpringMvcLoginControllerTest` 使用模拟登录服务，验证自定义上下文中的回跳目标和登录循环处理。

直接使用 `cat-boot` JAR 内的 `cat-home.war` 运行上述场景。核对 `WEB-INF/web.xml` 中 `/r/*`、`/s/*`、`/mvc/*` 均由 `spring-mvc-migration-servlet` 处理，`/s/launch` 走 `/s/*`。若 `r/t?op=vueData` 返回 HTML，检查实际加载的 Web 应用目录及 `cat.home.webapp` 是否覆盖了打包配置。

## 发布前复核

资源释放检查可在 Maven 命令中加入 `-Dio.netty.leakDetection.level=paranoid`。检查构建日志和 `cat-hadoop/target/surefire-reports/` 中的 `LEAK:` 和 `IllegalReferenceCountException`。原 `IndexTest` 告警的分配栈经过 `LocalIndex`、`Cat.logEvent` 和 `MessageSerializer`。若复现，按队列、发送线程和通道持有帧的顺序核对引用计数。

自然整点验收可单独发送第 1、2、3 条样本，等待整点和 3 分钟宽限期结束后重启并重载该小时，核对汇总为 3 次、1 次失败、平均 30 ms。
