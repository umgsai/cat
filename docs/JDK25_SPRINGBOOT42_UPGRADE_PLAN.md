# CAT JDK 25 + Spring Boot 4.2.1 升级计划

> 分支：`dev_202612_update`（起点 `48aa049be`）

## 目标

- 服务端模块用 JDK 25 构建和运行。
- Spring Boot 从 4.1.0 升到 4.2.1，Spring Framework 从 7.0.3 升到配套的 7.1.1。
- `cat-client` 保持 JDK 21 编译级别，不影响接入方。

不在本次范围内：`javax.servlet` 到 `jakarta.servlet` 的迁移、内嵌 Tomcat 9 的替换、Unidal 和 Hadoop 的升级。

## 已确认的事实

- Spring Boot 4.2.1 于 2026-12-17 发布，配套 Spring Framework 7.1.1，Java 基线为 17。
- Spring Boot 在本项目中只是启动外壳（`cat-boot` 仅使用 `SpringApplication.run`），4.2 的破坏性变更不涉及本项目。
- 内嵌 Tomcat 9.0.112 由项目自己锁定，不受 Boot 4.2 默认 Tomcat 11 的影响。
- Lombok 1.18.46 自 1.18.40 起支持 JDK 25，无需升级。
- 源码中没有直接使用 `sun.misc.Unsafe`、Security Manager 或 `javax.xml.bind`。
- Docker 镜像标签 `maven:3.9.12-eclipse-temurin-25` 和 `eclipse-temurin:25-jre` 均存在，且包含 linux/amd64。

## 基线

| 项目 | 结果 |
|---|---|
| JDK 21，`mvn verify`（改动前） | BUILD SUCCESS，468 个测试，0 失败，1 跳过，耗时 4 分 50 秒 |
| JDK 25，`mvn validate`（改动前） | BUILD FAILURE，enforcer 报错：JDK 25 不在允许范围 `[21,22)` |

各模块测试数：cat-client 68、cat-core 66、cat-hadoop 8、cat-consumer 34、cat-alarm 74、cat-home 218。

## 工具链

- JDK 25：`C:\Tools\zulu25.38.201-ca-jdk25.0.5.1-win_x64`
- JDK 21：`C:\Tools\zulu21.54.201-ca-jdk21.0.13.1-win_x64`
- Maven：`C:\Tools\apache-maven-3.10.3`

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
- 验证：JDK 25 下执行 `mvn -B -ntp verify`，结果为 BUILD SUCCESS，测试数与基线一致（468 个，0 失败，1 跳过）
- 若 mybatis-spring 4.0.0 与 Spring 7.1.1 不兼容导致失败，再单独评估升级 mybatis-spring，不提前改动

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
- 第 9 行：`cat:4.0-RC1-jdk21` 改为 `cat:4.0-RC1-jdk25`
- 验证：本机没有 Docker 命令，镜像构建需要在有 Docker 的环境执行 `docker build -f docker/Dockerfile .`

### 任务 5：服务脚本校验 JDK 25
- 文件路径：`script/cat_service.sh`
- 第 60 行：`JAVA_REQUIRED_MAJOR=${JAVA_REQUIRED_MAJOR:-21}` 改为 `25`
- 第 59、106 行注释中的 `JDK 21` 改为 `JDK 25`
- 第 91 行示例路径 `/opt/jdk-21/bin/java` 改为 `/opt/jdk-25/bin/java`
- 第 63、69、72 行注释中的 `JDK 21` 改为 `JDK 25`
- 验证：改动前，用 JDK 25 执行脚本的版本校验，输出 `JDK 21 is required`
- 验证：改动后，用 JDK 25 执行版本校验通过；用 JDK 21 执行时输出 `JDK 25 is required`

### 任务 6：JDK 25 启动冒烟
- 启动：`java -Dcat.home=<临时目录> -Dserver.port=18080 -jar cat-boot/target/cat-boot-4.0-RC1.jar`
- 验证：日志中出现 Spring Boot 和内嵌 Tomcat 启动成功的记录
- 验证：访问 `http://localhost:18080/cat/mvc/health` 返回成功
- 验证：访问一个 JSP 页面，日志中没有 JSP 编译错误（确认 406 个 JSP 能在 JDK 25 上编译）

### 任务 7：文档
- 在本文件末尾补充实际验证结果
- 在 `docs/JDK21_UPGRADE_PLAN.md` 开头加一行，指向本文件

## 提交拆分

1. 构建配置改为 JDK 25，cat-client 保持 21（任务 1）
2. Spring Boot 4.2.1 和 Spring Framework 7.1.1（任务 2）
3. CI、Docker、服务脚本改用 JDK 25（任务 3 到 5）
4. 升级计划和验证记录（任务 6 的结果和任务 7）

## 验证结果

（执行后补充）
