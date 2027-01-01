# Cat Client for Java

CAT Java 客户端要求 JDK 21 或更高版本。Web 应用使用 Jakarta Servlet 6.1，Spring Boot 应用使用 4.x。日志适配器按需使用应用提供的 reload4j、Log4j 2 或 Logback。

## 构建与验证

在仓库根目录执行以下命令，独立构建 `lib/java` 客户端。

```shell
mvn -f lib/java/pom.xml clean verify
```

`verify` 使用本机临时端口测试 TCP 上报、双节点故障恢复、满队列、日志、指标和 Spring Boot 4 内嵌 Tomcat。每个接入测试类在独立 JVM 中使用打包后的客户端。

客户端的已知风险、触发条件和待补充的验证场景见 [Java 客户端风险清单](../../docs/JAVA_CLIENT_RISKS.md)。

在 JDK 21 或 25 上完成客户端构建后，切换到 JDK 25，在仓库根目录执行以下命令。服务端会解码刚刚采集的 TCP 帧，核对 HTTP 请求、异常链路和指标。

```shell
mvn -pl cat-core -am "-Dtest=CodecCompatibilityTest,JavaClientProtocolIT" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

## 本机上报基准

在仓库根目录完成构建后，用完整 JDK 执行以下命令。基准在本机临时端口启动路由和 TCP 接收端，每条 URL 事务包含一个 Cache 事件，最多有 256 条待接收事务。接收端逐帧核对序号。

```shell
java -Xms128m -Xmx128m -cp lib/java/target/cat-client-4.2.0.jar lib/java/src/benchmark/java/ClientBenchmark.java
```

第 0 轮预热，随后测量 5 轮，每轮 30,000 条。延迟从提交到有限队列前开始计时，直到接收端读完整帧，包含等待空位的时间。`sender_B/frame` 只统计发送线程的分配量。堆占用在请求 GC 后采样，包含同进程的接收端。Netty 内存池统计包含可复用空间。单独运行泄漏检查时，在 `java` 后添加 `-DcheckLeaks=true`，该模式会影响计时。

Windows x64、JDK 25.0.5.1 下，每版启动 3 个独立 JVM，取 15 轮测量的中位数。数值用于本机对照。

| 客户端 | 帧/秒 | P50 / P95 / P99（毫秒） | 发送线程字节/帧 | 堆（KiB） | Netty 池化直接内存（KiB） |
| --- | ---: | ---: | ---: | ---: | ---: |
| `b5b1574f44` | 55,666 | 4.667 / 5.483 / 6.043 | 1,247 | 8,819 | 4,096 |
| NT1 直接写入 UTF-8 后 | 55,182 | 4.694 / 5.592 / 5.927 | 463 | 8,849 | 4,096 |

## 构建依赖与日志适配器

Lombok 仅在编译期为 7 个配置实体生成访问方法和对象比较方法。移除前需要保留这些方法的签名和行为。reload4j 支持已有的 `com.dianping.cat.log4j.CatAppender` 配置。三种日志适配器都由应用按需提供对应的日志库。

## 独立版本与发布

当前 Java 客户端版本为 `4.2.0`。`lib/java/pom.xml` 中的项目版本决定 JAR 文件名、清单、Maven 元数据和心跳属性 `java.cat.version`。

1. 在仓库根目录运行上面的构建和协议测试，再用 PowerShell 7 执行 `pwsh -File lib/java/release.ps1`。脚本检查发布 POM，在 `lib/java/target/SHA256SUMS` 中记录主包、源码包、Javadoc 和精简 POM 的摘要。
2. 准备正式版时，将客户端 POM 的项目版本改成 `X.Y.Z`，更新两份接入文档中的版本示例，再次构建并执行 `pwsh -File lib/java/release.ps1 -Tag java-client-vX.Y.Z`。用实际版本替换 `X.Y.Z`。
3. 在通过验证的提交上创建并推送同名标签，例如 `java-client-v4.2.0`。Maven Build CI 在 JDK 21、25 上验证客户端，并用服务端解码各自的 TCP 帧。两组通过后，发布任务复核 JDK 21 制品摘要，用工作流的 `GITHUB_TOKEN` 发布到该仓库的 GitHub Packages。手动运行工作流可下载验证后的制品。

## 安装

### 通过 Maven 添加依赖

执行 `mvn -f lib/java/pom.xml install` 将客户端安装到本地 Maven 仓库，然后在应用中添加以下依赖。

CAT 4.3.0 根工程中的 `cat-client` 随服务端构建为 `4.3.0`，外部应用使用 `lib/java` 独立发布的 `4.2.0`。如果本机安装过 CAT 4.2.0 根工程，旧模块与独立客户端的 Maven 坐标相同。需要同时使用这两个 4.2.0 构件时，可在安装独立客户端和构建接入应用的命令中都添加 `"-Dmaven.repo.local=D:/maven-repos/cat-java"`。

```xml
<dependency>
    <groupId>com.dianping.cat</groupId>
    <artifactId>cat-client</artifactId>
    <version>4.2.0</version>
</dependency>
```

使用已发布的正式版时，将依赖版本替换为对应标签中的版本号，在应用 POM 中加入以下仓库，并在 Maven `settings.xml` 中为 `github` 配置有包读取权限的凭据。

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/umgsai/cat</url>
    </repository>
</repositories>
```

### 直接引入 JAR

将 `lib/java/target/cat-client-4.2.0.jar` 加入应用的类路径。该 JAR 将 TCP 上报所需的 Netty 类打包到客户端私有包名下，应用可独立选择自己的 Netty 版本。

## 初始化

一些[准备工作](../_/preparations.zh-CN.md)需要在初始化 `cat client` 之前完成。

然后你需要在你的项目中创建 `src/main/resources/META-INF/app.properties` 文件, 并添加如下内容:
```
app.name={appkey}
```
> `appkey 只能包含英文字母 (a-z, A-Z)、数字 (0-9)、下划线 (\_) 和中划线 (-`)

#### 配置 `$CAT_HOME/client.xml`（默认 `~/.cat/client.xml`）

- 此文件用于配置cat-client连接服务端的地址，以10.1.1.1，10.1.1.2，10.1.1.3三台CAT服务器为例
- client_cache.xml是路由缓存文件，若路由出现错误，可以删除client_cache.xml，再重启服务


```xml  
    <?xml version="1.0" encoding="utf-8"?>
    <config mode="client">
        <servers>
            <server ip="10.1.1.1" port="2280" http-port="8080"/>
            <server ip="10.1.1.2" port="2280" http-port="8080"/>
            <server ip="10.1.1.3" port="2280" http-port="8080"/>
        </servers>
    </config>
```
> `2280是默认的CAT服务端接受数据的端口，不允许修改，http-port是Tomcat启动的端口，默认是8080，建议使用默认端口`

现在java的cat client会自动懒加载，已经没有必要手动初始化客户端。

## Quickstart

```java
Transaction t = Cat.newTransaction("URL", "pageName");

try {
    Cat.logEvent("URL.Server", "serverIp", Event.SUCCESS, "ip=${serverIp}");
    Cat.logMetricForCount("metric.key");
    Cat.logMetricForDuration("metric.key", 5);

    yourBusiness();

    t.setStatus(Transaction.SUCCESS);
} catch (Exception e) {
    t.setStatus(e);
    Cat.logError(e);
} finally {
    t.complete();
}
```

## API List

### Transaction

> 为了避免忘记关闭 Transaction, 建议在 finally 代码块中执行 complete。

```java
Transaction t = Cat.newTransaction("URL", "pageName");

try {
    yourBusiness();
    t.setStatus(Transaction.SUCCESS);
} catch (Exception e) {
    t.setStatus(e);
    Cat.logError(e);
} finally {
    t.complete();
}
```

我们提供了一系列 API 来对 Transaction 进行修改。

* addData
* setStatus
* setDurationStart
* setDurationInMillis
* setTimestamp
* complete

这些 API 使用很方便，参考如下代码：

```java
Transaction t = Cat.newTransaction("URL", "pageName");

try {
    t.setDurationInMillis(1000);
    t.setTimestamp(System.currentTimeMillis());
    t.setDurationStart(System.currentTimeMillis() - 1000);
    t.addData("content");
    t.setStatus(Transaction.SUCCESS);
} catch (Exception e) {
    t.setStatus(e);
    Cat.logError(e);
} finally {
    t.complete();
}
```

在使用 Transaction API 时，你可能需要注意以下几点：

1. 你可以调用 `addData` 多次，添加的数据会被 `&` 连接起来。
2. 同时指定 `duration` 和 `durationStart` 是没有意义的，尽管我们在样例中这样做了。
3. 不要忘记完成 transaction！否则你会得到一个毁坏的消息树以及内存泄漏！

### Event

#### Cat.logEvent

记录一个事件。

```java
# Log a event with success status and empty data.
Cat.logEvent("URL.Server", "serverIp");

# Log an event with given status and given data.
Cat.logEvent("URL.Server", "serverIp", Event.SUCCESS, "ip=${serverIp}");
```

#### Cat.logError

记录一个带有错误堆栈信息的 Error。

Error 是一种特殊的事件，它的 `type` 取决于传入的 `Throwable e`.

1. 如果 `e` 是一个 `Error`, `type` 会被设置为 `Error`。
2. 如果 `e` 是一个 `RuntimeException`, `type` 会被设置为 `RuntimeException`。
3. 其他情况下，`type` 会被设置为 `Exception`。

同时错误堆栈信息会被收集并写入 `data` 属性中。

```java
try {
    1 / 0;
} catch (Throwable e) {
    Cat.logError(e);
}
```

你可以向错误堆栈顶部添加你自己的错误消息，如下代码所示：

```java
Cat.logError("error(X) := exception(X)", e);
```

#### Cat.logErrorWithCategory

尽管 `name` 默认会被设置为传入的 `Throwable e` 的类名，你仍然可以使用这个 API 来复写它。

```java
Exception e = new Exception("syntax error");
Cat.logErrorWithCategory("custom-category", e);
```

就像 `logError` 一样，你也可以向错误堆栈顶部添加你自己的错误消息：

```java
Cat.logErrorWithCategory("custom-category", "?- X = Y, Y = 2", e);
```

### Metric

记录业务指标的总和或平均值。

```java
# Counter
Cat.logMetricForCount("metric.key");
Cat.logMetricForCount("metric.key", 3);

# Duration
Cat.logMetricForDuration("metric.key", 5);
```

我们每秒会聚合 metric。

举例来说，如果你在同一秒调用 count 三次（相同的 name），我们会累加他们的值，并且一次性上报给服务端。

在 `duration` 的情况下，我们用平均值来取代累加值。

## 集成

### 日志组件集成

- [log4j](./../../integration/log4j/README.md)
- [log4j2](./../../integration/log4j2/README.md)
- [logback](./../../integration/logback/README.md)

### URL监控集成

- [URL monitoring integration with web.xml](./../../integration/URL/README.md)
- [Spring Boot 4 注册 CatFilter](../../integration/spring-boot/CatFilterConfigure.java)

### 更多集成方案

更多集成方案，请参考[框架埋点方案集成](../../integration)。
