# CAT 4.3.0 发布说明

2027-01-01 · `dev_202612_update` · [v4.2.0 至 v4.3.0 的全部变更](https://github.com/umgsai/cat/compare/v4.2.0...v4.3.0)

## 主要变更

- **Web 和报表**。移除 Unidal Web 依赖、旧页面层和标签库。Spring MVC 统一处理 `/cat/r/*`、`/cat/s/*` 和 `/cat/mvc/*`，Vue 事务页入口为 `/cat/mvc/vue/r/t`。修复部分报表切换筛选条件后丢失查询参数的问题。
- **统计和告警**。修复小时报表重载导致的重复统计、告警窗口误报，以及告警恢复期间丢失新告警的问题。
- **告警策略兼容性**。旧策略缺少恢复时间或抑制时间时，分别按 1 分钟和 0 分钟处理，避免恢复扫描反复记录空指针异常。已有策略中的显式配置继续生效，无需迁移数据库。
- **消息投递**。修复路由切换后消息滞留、同步拒写导致发送线程退出和并发投递时计数遗漏的问题。线程池复用时隔离请求上下文和异常去重记录。
- **配置管理**。修复项目配置更新未落库和 Vue 回读配置时重复写入的问题。回归测试覆盖写入权限和服务重启后的配置读取。

## 从 4.2.0 升级

1. 使用 JDK 25 和 Maven 3.9.0 及以上版本，按 [源码构建步骤](../README.md#构建-cat-430) 先构建前端，再构建根工程。
2. 沿用 `cat.home` 下的 `datasources.xml` 和 `client.xml`。部署 `cat-boot/target/cat-boot-4.3.0.jar`。使用 [服务脚本](../script/cat_service.sh) 时将它部署为 `${HOME}/cat-boot.jar`，容器部署使用本地构建的 [cat:4.3.0-jdk25](../docker/README.md) 镜像。
3. 启动后检查 `/cat/mvc/health` 返回的 `status` 为 `UP`。访问 `/cat/mvc/vue/r/t` 核对请求量和失败数，从 Problem 页打开失败请求的 Logview 调用链。完整验证步骤见 [核心回归测试](CORE_REGRESSION_TESTS.md)。

根工程中的 `cat-client` 随服务端升级到 `4.3.0`。外部应用使用 `lib/java` 独立发布的 `com.dianping.cat:cat-client:4.2.0`，运行环境为 Java 21 及以上版本。接入方式见 [Java 客户端文档](../lib/java/README.zh-CN.md)。

## 验证结果

前端类型检查和生产构建通过。使用 JDK 25 执行 `clean verify`，全部 8 个 Maven 模块构建成功，511 项 Java 测试全部通过，跳过 0 项。

使用 `cat-boot-4.3.0.jar` 和临时 MariaDB 实例运行的 60 个端到端子用例全部通过，覆盖 Vue 事务页直达、消息接收、报表聚合，以及两次重启后的 Logview 读取、小时报表计数和项目配置持久化。
