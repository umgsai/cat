# CAT Java 客户端风险清单

扫描基线为提交 `55e79f4719`，范围为业务应用通过 Maven 或 JAR 引入的 [lib/java](../lib/java) 独立客户端 `com.dianping.cat:cat-client:4.2.0`。仓库根目录的 `cat-client` 模块另行维护。

本次静态扫描记录 **4 项 P0、10 项 P1**。下文列出源码中可确认的行为和可能产生的影响。实际内存增长速度、业务延迟和类加载器回收情况仍需在对应场景中验证。后续处理时，建议在回归通过后勾选对应条目，并附上修复提交和测试结果。

## P0 业务请求与资源占用

- [ ] **P0-1 监控逻辑可能中断请求或改变业务异常**

  `CatFilter.logTransaction` 在进入 `try` 前读取请求头、解析 URI 并创建事务。读取失败可能让请求跳过业务过滤器链。业务抛出的 `RuntimeException` 和 `Error` 会被包装成新的 `RuntimeException`。`finally` 中的 `customizeUri` 若抛错，还可能覆盖原异常并跳过 `complete()`。禁用 CAT 后，过滤器仍会包装响应并读取监控信息。[CatFilter.doFilter](../lib/java/src/main/java/com/dianping/cat/servlet/CatFilter.java#L78) · [CatFilter.logTransaction](../lib/java/src/main/java/com/dianping/cat/servlet/CatFilter.java#L237)

  **处理与验收**：隔离监控准备和收尾逻辑。模拟请求头、请求属性、状态转换失败，核对业务链恰好执行一次，响应内容一致。对 `IOException`、`ServletException`、`RuntimeException` 和 `Error` 校验抛出的对象与业务原对象相同。禁用时验证原始请求和响应直接传递。

- [ ] **P0-2 动态类型、指标和远程应用名可能持续占用内存**

  例如 `Cat.newTransaction("Order-" + orderId, "create")` 会为不同订单创建不同的事务类型。下表列出需要分别验证的缓存和聚合窗口。

  | 位置 | 键与保留方式 |
  | --- | --- |
  | [DefaultTransaction.isProblem](../lib/java/src/main/java/com/dianping/cat/message/internal/DefaultTransaction.java#L170) | `thresholds` 按事务类型长期缓存。`clearCache()` 只清理按分钟记录的 `problems`。 |
  | [MessageTreeTypeParser.parseMessageType](../lib/java/src/main/java/com/dianping/cat/configuration/MessageTreeTypeParser.java#L37) | `messageTypes` 按类型缓存分类，刷新规则时已有缓存仍生效。 |
  | [EventAggregator](../lib/java/src/main/java/com/dianping/cat/analyzer/EventAggregator.java#L42) 和 [TransactionAggregator](../lib/java/src/main/java/com/dianping/cat/analyzer/TransactionAggregator.java#L46) | 每次切换窗口都把旧类型重新插入新表。历史类型越多，常驻对象和每轮遍历成本越高。 |
  | [MetricTagAggregator.makeSureMetricExist](../lib/java/src/main/java/com/dianping/cat/analyzer/MetricTagAggregator.java#L193) | 单个指标的标签组合有上限，同一窗口的指标名称总数缺少上限，短时突发可能产生较高内存峰值。 |
  | [MessageIdFactory.getNextId](../lib/java/src/main/java/com/dianping/cat/message/internal/MessageIdFactory.java#L123) | 按远程 `domain` 存储计数器，跨小时重置计数时仍保留键。 |

  **处理与验收**：为长期缓存和单个窗口分别设定上限及超限行为。持续输入唯一类型、名称、标签和远程 `domain`，跨窗口、跨小时检查键数、GC 后存活堆和聚合耗时。核对规则刷新生效、聚合总量可解释、消息 ID 无重复。

- [ ] **P0-3 发送队列按条数限流，大消息积压可能挤占业务堆**

  发送端有普通队列 5,000 条、高优先级队列 2,500 条、小事务队列 5,000 条。单条消息树可包含子事务、SQL 和异常堆栈。断网或接收端变慢时，消息树在队列中积压。入队失败后，调用线程还会递归遍历消息树做本地聚合。[TcpSocketSender](../lib/java/src/main/java/com/dianping/cat/message/io/TcpSocketSender.java#L103) · [PriorityMessageQueue](../lib/java/src/main/java/com/dianping/cat/message/queue/PriorityMessageQueue.java#L34) · [LocalAggregator](../lib/java/src/main/java/com/dianping/cat/analyzer/LocalAggregator.java#L38)

  按三个队列的名义容量合计 12,500 条估算，若每条消息树独占 10 KiB，合计约 122 MiB。每条 100 KiB 时约 1.19 GiB。实际占用取决于消息合并、队列填充率和对象共享情况，这两个数值仅用于容量估算。

  **处理与验收**：限制单条消息大小、队列总字节数和过载时的聚合开销。在小堆 JVM 中分别模拟断网、慢接收和恢复，持续发送含大字段和多层子事务的消息。记录堆、直接内存、丢弃量和请求 P99，验证业务可持续响应、内存受控、恢复后新消息可送达。

- [ ] **P0-4 异常高峰时请求线程可能排队写日志**

  `CatFilter` 捕获业务异常后直接调用 `CatLogger.warn` 打印堆栈。`CatLogger.out` 持有同一把锁，默认文件模式下每次写入都会 `flush()`。这条本地日志路径独立于 `Cat.logError` 上报时按异常类每分钟最多 80 次的堆栈采样，慢磁盘会放大请求等待时间。[CatFilter](../lib/java/src/main/java/com/dianping/cat/servlet/CatFilter.java#L262) · [CatLogger.out](../lib/java/src/main/java/com/dianping/cat/log/CatLogger.java#L212) · [DefaultMessageProducer.recordStackTrace](../lib/java/src/main/java/com/dianping/cat/message/internal/DefaultMessageProducer.java#L239)

  **处理与验收**：保留现有异常日志和堆栈采样限制，补齐本地重复日志限流。并发触发同类异常，分别模拟慢盘和写入失败。检查首条异常可定位、重复日志量受控、跨分钟采样恢复，并对比业务线程锁等待时间和请求 P99。

## P1 生命周期、并发和数据保护

- [ ] **P1-1 线程复用时可能残留链路上下文**

  `flush` 在发送成功返回后才重置上下文，常规 `reset` 清理字段后仍保留 `ThreadLocal` 对象。异常退出时可能遗留事务栈、链路 ID 或异常引用。建议在同一工作线程上连续执行失败请求和正常请求，验证后者独立建链，前一请求的对象可回收。[DefaultMessageManager.flush](../lib/java/src/main/java/com/dianping/cat/message/internal/DefaultMessageManager.java#L85) · [Context.reset](../lib/java/src/main/java/com/dianping/cat/message/internal/DefaultMessageManager.java#L404)

- [ ] **P1-2 应用卸载后后台线程和 JVM 关闭钩子可能继续持有类加载器**

  客户端启动常驻线程并注册关闭钩子，`Cat.disable()` 只切换开关。建议明确应用卸载时的资源释放入口。使用独立类加载器反复加载、初始化和卸载 JAR，检查 CAT 线程数、文件句柄和旧类加载器弱引用，验证重复关闭安全。[Threads.Manager](../lib/java/src/main/java/com/dianping/cat/util/Threads.java#L137) · [MessageIdFactory.initialize](../lib/java/src/main/java/com/dianping/cat/message/internal/MessageIdFactory.java#L233) · [Cat.disable](../lib/java/src/main/java/com/dianping/cat/Cat.java#L123)

- [ ] **P1-3 初始化时改写 JVM 网络属性**

  `NetworkInterfaceManager` 设置 `java.net.preferIPv4Stack=true`，可能影响同进程其他组件的网络选择。建议将地址选择限定在客户端内部，在 IPv4、IPv6 和双栈环境核对初始化前后的系统属性及业务连接行为。[NetworkInterfaceManager](../lib/java/src/main/java/com/dianping/cat/configuration/NetworkInterfaceManager.java#L37)

- [ ] **P1-4 采集堆栈时开启 JVM 线程竞争监控**

  `buildJstack()` 主动开启 JVM 级线程竞争监控。建议尊重宿主已有设置，分别在关闭、开启和 JVM 不支持该能力时验证心跳行为，检查采集前后开关值及 CPU 开销。[StatusUpdateTask.buildJstack](../lib/java/src/main/java/com/dianping/cat/status/StatusUpdateTask.java#L197)

- [ ] **P1-5 周期性采集全量线程堆栈可能引起延迟尖峰**

  默认启用的心跳堆栈采集调用 `dumpAllThreads` 并序列化结果。建议用不同规模的平台线程池对比采集开关开启和关闭时的 CPU、分配量、消息大小及请求 P99，验证 `Cat.disableJstack()` 和 `jstack_enable=false` 两个入口。[Cat.isJstackEnabled](../lib/java/src/main/java/com/dianping/cat/Cat.java#L69) · [StatusUpdateTask](../lib/java/src/main/java/com/dianping/cat/status/StatusUpdateTask.java#L189)

- [ ] **P1-6 损坏的消息 ID 文件可能触发过大内存分配**

  恢复同一小时的 `.mark` 文件时，客户端按文件中的 `domainLength` 直接创建字节数组。建议在分配前校验条目数量、长度及剩余字节数。用截断文件、异常长度和正常旧文件验证可控恢复、正常启动及后续 ID 生成。[MessageIdFactory.initialize](../lib/java/src/main/java/com/dianping/cat/message/internal/MessageIdFactory.java#L198)

- [ ] **P1-7 同一 JVM 内不同应用可能互相覆盖客户端配置**

  显式配置初始化会写入 JVM 系统属性 `cat-client-config`，配置服务也从该属性读取。建议用两个独立类加载器按不同顺序初始化不同的 `domain` 和服务器，核对上报目标各自正确，宿主预设属性保持原值。[Cat.initializeInternal](../lib/java/src/main/java/com/dianping/cat/Cat.java#L340) · [DefaultClientConfigService](../lib/java/src/main/java/com/dianping/cat/configuration/DefaultClientConfigService.java#L60)

- [ ] **P1-8 并发切换聚合窗口时可能遗漏计数**

  事件和事务聚合器替换映射后，已拿到旧表条目的线程仍可更新旧计数，上传线程可能已经读过该条目。建议并发写入、轮换并排空最后一个窗口，核对全部窗口的总数、失败数和耗时总和与输入一致。已有指标窗口并发测试可作参考。[EventAggregator](../lib/java/src/main/java/com/dianping/cat/analyzer/EventAggregator.java#L42) · [TransactionAggregator](../lib/java/src/main/java/com/dianping/cat/analyzer/TransactionAggregator.java#L46) · [MetricWindowTest](../lib/java/src/test/java/com/dianping/cat/analyzer/MetricWindowTest.java#L16)

- [ ] **P1-9 心跳异常可能连带中断配置刷新和缓存清理**

  心跳、配置刷新和缓存清理顺序运行，循环中的 `try` 只覆盖后续定时等待。若堆栈采集等步骤的异常逃出该轮，后台任务可能退出。建议分别注入采集和刷新失败，核对下一轮心跳、配置刷新及过期缓存清理仍能执行，错误日志遵守采样限制。[StatusUpdateTask.run](../lib/java/src/main/java/com/dianping/cat/status/StatusUpdateTask.java#L323)

- [ ] **P1-10 请求参数和来源地址可能携带敏感信息**

  过滤器直接拼接完整查询字符串、`Referer`、转发 IP 和 `User-Agent`。当 URL 包含令牌、手机号等字段时，原值可能进入监控消息。建议明确采集字段和脱敏规则，用虚构标记值覆盖重复参数、编码参数和来源 URL，检查解码后的上报帧与本地日志。[CatFilter.logRequestClientInfo](../lib/java/src/main/java/com/dianping/cat/servlet/CatFilter.java#L193) · [CatFilter.logRequestPayload](../lib/java/src/main/java/com/dianping/cat/servlet/CatFilter.java#L213)

## 原包性能基线

使用 JDK 25、`-Xms128m -Xmx128m` 和本机 TCP 接收端运行原包。每条 URL 事务附带一个 Cache 事件，最多同时等待 256 条。单个 JVM 预热 1 轮后测量 5 轮，每轮 30,000 条，正式轮次共收到 150,000 条。以下为五轮中位数。[基准程序](../lib/java/src/benchmark/java/ClientBenchmark.java#L67) · [复现命令与指标口径](../lib/java/README.zh-CN.md#本机上报基准)

| 吞吐量 | 投递 P50 | 投递 P95 | 投递 P99 | 发送线程分配量 | 请求 GC 后堆占用 | Netty 池化直接内存 |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 60,101 帧/秒 | 4.166 ms | 5.227 ms | 5.699 ms | 463 B/帧 | 8,934 KiB | 4,096 KiB |

投递延迟从提交前计到本机接收端读完整帧，包含等待空位的时间。堆数据包含同进程接收端。业务接口额外耗时需要在相同业务负载下单独对照测量。断网、大消息、高基数、异常风暴、热部署和长时间运行均待专项验证。

## 建议处理顺序与回归

| 阶段 | 风险编号 | 重点验证 |
| --- | --- | --- |
| 1 | P0-1、P0-4 | 业务调用次数、异常原样传递、日志采样和慢盘下的请求延迟 |
| 2 | P0-2、P0-3 | 缓存与队列容量、断网过载、恢复上报和小堆稳定性 |
| 3 | P1-1、P1-2、P1-6 | 线程复用、应用卸载、文件损坏恢复 |
| 4 | P1-3、P1-4、P1-5、P1-7、P1-8、P1-9 | 宿主 JVM 设置、心跳开销、配置隔离和并发计数 |
| 5 | P1-10 及全量回归 | 敏感字段、故障注入、协议兼容和长时间压测 |

已有测试覆盖 [Web 接入](../lib/java/src/it/consumer/src/test/java/BootHttpTest.java)、[离线启动与恢复](../lib/java/src/it/consumer/src/test/java/OfflineStartupTest.java)、[满队列](../lib/java/src/it/consumer/src/test/java/OfflineClientTest.java) 和 [线程复用](../lib/java/src/test/java/com/dianping/cat/ConcurrentMessageTest.java)。后续可在这些入口补充对应故障场景，按 [构建与验证](../lib/java/README.zh-CN.md#构建与验证) 分别在 JDK 21、25 上验证打包后的客户端，并用 JDK 25 执行服务端协议回归。

建议在同一环境、相同请求组合和并发度下对比未接入 CAT、接入原包、接入修复包三组结果。以业务接口 P99 相对未接入组增幅不超过 5% 作为初始评估目标。连续运行 24 小时，按稳定负载时段观察 GC 后存活堆、直接内存、线程和句柄趋势，检查故障恢复后是否回落。上述目标待实际验证。
