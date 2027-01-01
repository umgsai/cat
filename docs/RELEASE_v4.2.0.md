# CAT 4.2.0 发布说明

2026-12-26 · `dev_202612_update` · [v4.1.0 至 v4.2.0 的全部变更](https://github.com/umgsai/cat/compare/v4.1.0...v4.2.0)

**升级前请先把服务端的构建和运行环境切换到 JDK 25。** Maven 要求 3.9.0 及以上版本。根工程的 `cat-client` 仍以 Java 21 为编译目标，应用端可继续使用 Java 21 加载该模块的字节码。

## 主要变更

| 范围 | 相对 v4.1.0 的变化 |
| --- | --- |
| 服务端 | Spring Boot 从 4.1.0 升至 4.2.1，Spring Framework 从 7.0.3 升至 7.1.1。内嵌 Tomcat 升至 9.0.125，沿用 `javax.servlet`。 |
| 消息与存储 | Netty 升至 4.2.22.Final。Hadoop 从 2.4.1 升至 3.5.0，`cat-hadoop` 使用 `hadoop-client-api` 编译，运行时加载 `hadoop-client-runtime`。 |
| 数据访问 | MyBatis 升至 3.6.0，MyBatis-Spring 升至 4.1.0。新增 H2 MySQL 模式下的 Mapper 增删改查测试。 |
| 管理端 | 升级至 Vite 8、TypeScript 6 和 Vue 3.5.48。切换到 `@lucide/vue` 图标包，更新 Element Plus、CodeMirror 和 Playwright。 |
| 构建与部署 | Maven 构建和发布工作流、Docker 镜像、`cat_service.sh` 统一使用 Java 25。更新 Maven 编译、测试、资源和依赖插件。 |

## 从 4.1.0 升级

1. 用 `java -version` 和 `mvn -version` 确认两者都使用 JDK 25。按 [源码构建步骤](https://github.com/umgsai/cat/blob/v4.2.0/README.md#构建-cat-420) 先生成前端资源，再执行 Maven 构建。若原服务从 `target` 目录启动，请在独立目录构建，避免 `clean` 清除运行中的文件。
2. 沿用原有 `cat.home` 下的 `datasources.xml` 和 `client.xml`。本次版本差异中没有数据库表结构变更。首次部署时可在空的 `cat` 数据库中导入 [初始化脚本](../script/CatApplication.sql)。
3. 将服务端部署包更新为 `cat-boot/target/cat-boot-4.2.0.jar`。使用 [服务脚本](../script/cat_service.sh) 时，部署到 `${HOME}/cat-boot.jar`。容器部署使用本地构建的 `cat:4.2.0-jdk25` 镜像，详见 [Docker 部署](../docker/README.md)。
4. 启动后访问 `/cat/mvc/health` 并确认 `status` 为 `UP`。随后发送测试请求，在 Transaction 页核对请求数和失败数，并从 Problem 页打开对应的 Logview 调用链。

在独立运行目录直接启动 JAR 时，可按实际路径和端口调整以下示例。`cat.boot.baseDir` 指向 Tomcat 专用工作目录，启动时应用会清理这个目录。

```bash
java -Dcat.home=/data/appdatas/cat -Dcat.boot.baseDir=/data/appdatas/cat/work/tomcat-8080 -Dserver.port=8080 -jar cat-boot-4.2.0.jar
```

## 回归测试

发布前通过前端生产构建和全部 8 个 Maven 模块的 `clean verify`。Java 测试共 477 个，476 个通过、1 个跳过。使用 `cat-boot-4.2.0.jar` 运行的 5 个端到端场景全部通过。[完整验证记录](JDK25_SPRINGBOOT42_UPGRADE_PLAN.md#验证结果)

- 扩展 Maven 测试套件，覆盖 Spring MVC 控制器、告警规则、MyBatis Mapper、客户端协议、整点窗口切换以及 GZIP 和 Snappy 消息块重开读取。
- 增加 5 个端到端场景。测试在独立的 MariaDB 实例上启动 CAT，通过 TCP 发送消息，核对 URL 聚合和耗时、应用与主机过滤、嵌套事件状态、Problem 关联及 Logview 内容。运行步骤见 [核心回归测试](CORE_REGRESSION_TESTS.md)。
- 已知事项包括 `MessageContextTest.testAsyncContext` 的原有跳过标记，以及 `cat-hadoop` 的 `IndexTest` 运行期间出现的 Netty `ByteBuf.release()` 泄漏告警。
