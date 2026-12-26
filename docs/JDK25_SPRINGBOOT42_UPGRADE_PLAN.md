# CAT 4.2.0 的 JDK 25 和 Spring Boot 4.2.1 升级记录

> 分支 `dev_202612_update`，升级起点 `48aa049be`。部署步骤见 [CAT 4.2.0 发布说明](RELEASE_v4.2.0.md)。

## 目标

- 服务端模块用 JDK 25 构建和运行。
- Spring Boot 从 4.1.0 升到 4.2.1，Spring Framework 从 7.0.3 升到配套的 7.1.1。
- `cat-client` 保持 JDK 21 编译级别，不影响接入方。

服务端沿用 `javax.servlet` 和内嵌 Tomcat 9。后续依赖更新将 Unidal `web-framework` 升至 4.1.1，并切换至 Hadoop 3.5.0 客户端。

## 已确认的事实

- Spring Boot 4.2.1 于 2026-12-17 发布，配套 Spring Framework 7.1.1，Java 基线为 17。
- Spring Boot 在本项目中只是启动外壳（`cat-boot` 仅使用 `SpringApplication.run`），4.2 的破坏性变更不涉及本项目。
- 项目在根 POM 中指定内嵌 Tomcat 9.0.125 和 Lombok 1.18.48。
- 源码中没有直接使用 `sun.misc.Unsafe`、Security Manager 或 `javax.xml.bind`。
- Docker 镜像标签 `maven:3.9.12-eclipse-temurin-25` 和 `eclipse-temurin:25-jre` 均存在，且包含 linux/amd64。

## 基线

| 项目 | 结果 |
|---|---|
| JDK 21，`mvn verify`（改动前） | BUILD SUCCESS，468 个测试，0 失败，1 跳过，耗时 4 分 50 秒 |
| JDK 25，`mvn validate`（改动前） | BUILD FAILURE，enforcer 报错：JDK 25 不在允许范围 `[21,22)` |

各模块测试数：cat-client 68、cat-core 66、cat-hadoop 8、cat-consumer 34、cat-alarm 74、cat-home 218。

## 工具链

- Maven Enforcer 要求 JDK 25 和 Maven 3.9.0 及以上版本。用 `mvn -version` 确认实际使用的 JDK。
- 发布验证使用 Zulu JDK 25.0.5.1、Maven 3.9.12 和 Node.js 26.15.1。

## 任务

### 任务 1：JDK 25 构建基线，cat-client 保持 21
- 文件路径：`pom.xml`
- 第 563 行：`<version>[21,22)</version>` 改为 `<version>[25,26)</version>`
- 第 611 行：`<maven.compiler.release>21</maven.compiler.release>` 改为 `25`
- 第 398、400、401 行：Eclipse 配置中的 `21` 改为 `25`
- 文件路径：`cat-client/pom.xml`
- 在 `<dependencies>` 之前增加：
  ```xml
  <properties>
    <maven.compiler.release>21</maven.compiler.release>
  </properties>
  ```
- 验证：JDK 25 下执行 `mvn -B -ntp -DskipTests package`，结果为 BUILD SUCCESS
- 验证：`cat-client/target/classes` 下任一 `.class` 文件头的版本号为 65（JDK 21），`cat-core/target/classes` 下为 69（JDK 25）

### 任务 2：Spring Boot 4.2.1 和 Spring Framework 7.1.1
- 文件路径：`pom.xml`
- 第 628 行：`<spring-boot.version>4.1.0</spring-boot.version>` 改为 `4.2.1`
- 第 629 行：`<spring-framework.version>7.0.3</spring-framework.version>` 改为 `7.1.1`
- 依赖更新后使用 MyBatis 3.6.0 和 MyBatis-Spring 4.1.0。回归测试在原有 468 个用例的基础上补充了消息链路和存储测试。

### 任务 3：CI 使用 JDK 25
- 文件路径：`.github/workflows/maven-build.yml`
- 第 27 行：`Set up JDK 21` 改为 `Set up JDK 25`
- 第 30 行：`java-version: '21'` 改为 `'25'`
- 文件路径：`.github/workflows/maven-deploy.yml`
- 第 20 行：`Set up JDK 21` 改为 `Set up JDK 25`
- 第 23 行：`java-version: '21'` 改为 `'25'`
- 验证：两个文件改动处上下文一致，无其他差异

### 任务 4：Docker 镜像换为 JDK 25
- 文件路径：`docker/Dockerfile`
- 第 1 行：`maven:3.9.12-eclipse-temurin-21` 改为 `maven:3.9.12-eclipse-temurin-25`
- 第 14 行：`eclipse-temurin:21-jre` 改为 `eclipse-temurin:25-jre`
- 文件路径：`docker/docker-compose.yml`
- 镜像名为 `cat:4.2.0-jdk25`，Dockerfile 从构建阶段复制 `cat-boot-4.2.0.jar`。构建命令见 [Docker 部署](../docker/README.md)。

### 任务 5：服务脚本校验 JDK 25
- 文件路径：`script/cat_service.sh`
- 第 60 行：`JAVA_REQUIRED_MAJOR=${JAVA_REQUIRED_MAJOR:-21}` 改为 `25`
- 第 59、106 行注释中的 `JDK 21` 改为 `JDK 25`
- 第 91 行示例路径 `/opt/jdk-21/bin/java` 改为 `/opt/jdk-25/bin/java`
- 第 63、69、72 行注释中的 `JDK 21` 改为 `JDK 25`
- 验证：改动前，用 JDK 25 执行脚本的版本校验，输出 `JDK 21 is required`
- 验证：改动后，用 JDK 25 执行版本校验通过；用 JDK 21 执行时输出 `JDK 25 is required`

### 任务 6：JDK 25 启动冒烟
- 启动：`java -Dcat.home=.tmp-cat-home -Dserver.port=18080 -jar cat-boot/target/cat-boot-4.2.0.jar`
- 验证：日志中出现 Spring Boot 和内嵌 Tomcat 启动成功的记录
- 验证：访问 `http://localhost:18080/cat/mvc/health` 返回成功
- JSP 冒烟检查可访问一个 JSP 页面并检查编译日志。完整的消息与报表验证见 [核心回归测试](CORE_REGRESSION_TESTS.md)。

### 任务 7：文档
- 在本文件末尾补充实际验证结果
- 在 `docs/JDK21_UPGRADE_PLAN.md` 开头加一行，指向本文件

## 提交拆分

1. 构建配置改为 JDK 25，cat-client 保持 21（任务 1）
2. Spring Boot 4.2.1 和 Spring Framework 7.1.1（任务 2）
3. CI、Docker、服务脚本改用 JDK 25（任务 3 到 5）
4. 升级计划和验证记录（任务 6 的结果和任务 7）

## 验证结果

2026-12-26 在 Windows 上使用独立构建目录验证 CAT 4.2.0。

| 检查项 | 结果 |
| --- | --- |
| `npm run build` | Vue 类型检查和 Vite 生产构建通过。已检查可执行 JAR 内的 Vue 和 JSP 版本说明，以及入口引用的 JS 和 CSS。 |
| `mvn -B -o -ntp clean verify` | 8 个模块构建成功。477 个测试中 476 个通过，1 个跳过，0 个失败，0 个错误。 |
| 字节码 | `cat-client` 中 `Cat.class` 的主版本为 65（Java 21），`cat-core` 中 `CatConstants.class` 为 69（Java 25）。 |
| `node --test script/core-regression.test.mjs` | 在临时 MariaDB 环境下启动 `cat-boot-4.2.0.jar`，健康检查返回 `UP`，5 个端到端子用例全部通过。 |

`MessageContextTest.testAsyncContext` 仍带有 `@Ignore`，`IndexTest` 运行时仍出现 Netty `ByteBuf` 泄漏告警。详见 [核心回归测试](CORE_REGRESSION_TESTS.md)。本机缺少 Docker 命令，镜像构建尚未实测。
