# Cat Client for Java

[中文文档](./README.zh-CN.md)

The CAT Java client requires JDK 21 or later. Web applications use Jakarta Servlet 6.1. Spring Boot applications use 4.x. The optional logging adapters use the application's reload4j, Log4j 2, or Logback installation.

## Build and verify

Run this command from the repository root to build the standalone client in `lib/java`.

```shell
mvn -f lib/java/pom.xml clean verify
```

`verify` tests TCP reporting, failover, full queues, logging, metrics, and Spring Boot 4 with embedded Tomcat on loopback ports. Each integration test class uses the packaged client in its own JVM.

After building the client on JDK 21 or 25, use JDK 25 from the repository root to decode the captured TCP frames with the server and check HTTP requests, exception traces, and metrics.

```shell
mvn -pl cat-core -am "-Dtest=CodecCompatibilityTest,JavaClientProtocolIT" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

## Loopback reporting benchmark

After building the JAR, run this command from the repository root with a full JDK. The benchmark starts a router and a TCP receiver on local ephemeral ports. Each URL transaction contains one Cache event. The receiver checks every sequence number with up to 256 outstanding transactions.

```shell
java -Xms128m -Xmx128m -cp lib/java/target/cat-client-4.2.0.jar lib/java/src/benchmark/java/ClientBenchmark.java
```

Round 0 warms up the client. Each of the next five rounds measures 30,000 transactions. Latency includes waiting for space in the benchmark window and ends when the receiver reads the complete frame. `sender_B/frame` covers allocations on the sender thread. Heap samples follow a GC request and include the receiver. Netty pool sizes include reusable memory. For a separate leak check, add `-DcheckLeaks=true` after `java`. Leak tracking affects timings.

Local measurements on Windows x64 with JDK 25.0.5.1 show the median of 15 rounds across three fresh JVMs per build.

| Client | Frames/s | P50 / P95 / P99 (ms) | Sender bytes/frame | Heap (KiB) | Netty pooled direct (KiB) |
| --- | ---: | ---: | ---: | ---: | ---: |
| `b5b1574f44` | 55,666 | 4.667 / 5.483 / 6.043 | 1,247 | 8,819 | 4,096 |
| Direct NT1 UTF-8 writes | 55,182 | 4.694 / 5.592 / 5.927 | 463 | 8,849 | 4,096 |

## Build dependencies and logging adapters

Lombok generates accessors and equality methods for seven configuration entities at compile time. Removing it requires preserving those signatures and behavior. Existing `com.dianping.cat.log4j.CatAppender` configurations use reload4j. Applications supply the logging library for each adapter they use.

## Independent versioning and releases

The current Java client version is `4.2.0`. The project version in `lib/java/pom.xml` determines the JAR name, manifest, Maven metadata and `java.cat.version` heartbeat field.

1. From the repository root, run the build and protocol tests above, then run `pwsh -File lib/java/release.ps1` with PowerShell 7. It checks the packaged POM and writes SHA-256 digests for the main JAR, sources, Javadoc and reduced POM to `lib/java/target/SHA256SUMS`.
2. For a release, set the client project version to `X.Y.Z`, update the version examples in both client READMEs, rebuild and run `pwsh -File lib/java/release.ps1 -Tag java-client-vX.Y.Z`. Substitute the release version for `X.Y.Z`.
3. Create and push the matching tag on the verified commit, for example `java-client-v4.2.0`. Maven Build CI verifies the client on JDK 21 and 25 and runs the server decoder against both sets of TCP captures. After both jobs pass, the publish job validates the JDK 21 checksums and publishes those artifacts to the repository's GitHub Packages with `GITHUB_TOKEN`. Manual runs provide a downloadable build.

## Installation

### Maven

Run `mvn -f lib/java/pom.xml install` to install the client locally, then add the dependency below to your application.

The CAT root build produces `cat-client:4.4.0-SNAPSHOT`. External applications use the standalone `lib/java` client at `4.2.0`. The older CAT 4.2.0 root build used the same Maven coordinates as the standalone client. If you need both 4.2.0 artifacts, add `"-Dmaven.repo.local=D:/maven-repos/cat-java"` to both the standalone client installation and application build commands.

```xml
<dependency>
    <groupId>com.dianping.cat</groupId>
    <artifactId>cat-client</artifactId>
    <version>4.2.0</version>
</dependency>
```

For a published release, use the version from its tag. Add this repository to the application POM and configure credentials with package read access for server ID `github` in Maven `settings.xml`.

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/umgsai/cat</url>
    </repository>
</repositories>
```

### JAR

Add `lib/java/target/cat-client-4.2.0.jar` to your application's classpath. The JAR bundles the Netty classes required for TCP reporting under a private package, so the application can choose its own Netty version.

## Initialization

Some [preparations](../_/preparations.md) needs to be done before initializing `cat-client`.

Then you have to create the `src/main/resources/META-INF/app.properties` file in your project with the following contents:
```
app.name={appkey}
```
> Only English characters (a-z, A-Z), numbers (0-9), underscore (\_) and dash (-) are allowed in appkey.

#### Configure `$CAT_HOME/client.xml` (default `~/.cat/client.xml`)

- This file is used to configure the address of the server.
- client_cache.xml is the route cache file，if route error occurs，delete client_cache.xml and restart the server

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
> `2280 is the default port for the CAT server， modification is not allowed，http-port is the port that tomcat starts, the default is 8080, it is recommended to use the default port`


Since java cat client will be lazily initialized, it's not necessary to initialize it manually.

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

> To avoid forgetting to complete the Transaction, it's better to surround the Transaction by a try-catch-finally block.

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

We offered a series of APIs to modify the Transaction.

* addData
* setStatus
* setDurationStart
* setDurationInMillis
* setTimestamp
* complete

These APIs can be easily used with the following codes.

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

There is something you have to know about the transaction APIs:

1. You can call `addData` several times, the added data will be connected by `&`.
2. It's meaningless to specify `duration` and `durationStart` in the same transaction, although we did so in the example :)
3. Never forget to complete the transaction! Or you will get corrupted message trees and memory leaks!

### Event

#### Cat.logEvent

Log an event.

```java
# Log an event with success status and empty data.
Cat.logEvent("URL.Server", "serverIp");

# Log an event with given status and given data.
Cat.logEvent("URL.Server", "serverIp", "failed", "ip=${serverIp}");
```

#### Cat.logError

Log an error with error stack info.

Error is a special event, the type of it depend on the class of the given `Throwable e`.

1. If `e` is an instanceof `Error`, the `type` will be set to `Error`.
2. Else if `e` is an instanceof `RuntimeException`, the `type` will be set to `RuntimeException`.
3. The `type` will be set to `Exception` in the other cases.

`name` will be set to the `e.getClass().getName()` by default.

And the stack info will be built and set to `data`.

```java
try {
    1 / 0;
} catch (Exception e) {
    Cat.logError(e);
}
```

You can append your own error message to the top of the stack info like this:

```java
Cat.logError("error(X) := exception(X)", e);
```

#### Cat.logErrorWithCategory

Though `name` has been set to the classname of the given `throwable e` by default, you can use this API to overwrite it.

```java
Exception e = new Exception("syntax error");
Cat.logErrorWithCategory("custom-category", e);
```

Like `logError`, you can also append your own error message to the top of the stack info.

```java
Exception e = new Exception("syntax error");
Cat.logErrorWithCategory("custom-category", "?- X = Y, Y = 2", e);
```

### Metric

```java
# Counter
Cat.logMetricForCount("metric.key");
Cat.logMetricForCount("metric.key", 3);

# Duration
Cat.logMetricForDuration("metric.key", 5);
```

We do aggregation every second.

For example, if you have called count 3 times in one second (with the same name), we will just summarize the value of them and report once to the server.

In the case of `duration`, we use `averaged` value instead of `summarized` value.

## Integration

### Log component integration

* [log4j](../../integration/log4j/README.md)
* [log4j2](../../integration/log4j2/README.md)
* [logback](../../integration/logback/README.md)

### URL monitoring integration

* [URL monitoring integration with web.xml](../../integration/URL/README.md)
* [Register CatFilter with Spring Boot 4](../../integration/spring-boot/CatFilterConfigure.java)

### Other integration solutions

Please refer to [integration](../../integration) for further information.
