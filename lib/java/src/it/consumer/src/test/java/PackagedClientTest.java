import com.dianping.cat.Cat;
import com.dianping.cat.configuration.ApplicationEnvironment;
import com.dianping.cat.log4j.CatAppender;
import com.dianping.cat.log4j.Log4j2Appender;
import com.dianping.cat.logback.CatLogbackAppender;
import com.dianping.cat.servlet.CatFilter;
import com.dianping.cat.status.http.HttpStats;
import com.dianping.cat.status.system.StaticInfoCollector;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.core.config.plugins.util.PluginManager;
import org.junit.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.mock.web.MockFilterConfig;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;

import static org.junit.Assert.*;

public class PackagedClientTest {
    @Test
    public void runtimeContainsOnlyTheShadedClient() throws Exception {
        Path jar = Path.of(Cat.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertEquals(jar.toString(), Files.readString(Path.of("target/runtime.txt")).trim());
        try (JarFile client = new JarFile(jar.toFile())) {
            assertNotNull(client.getEntry("com/dianping/cat/internal/shaded/io/netty/bootstrap/Bootstrap.class"));
            assertFalse(client.stream().anyMatch(entry -> entry.getName().startsWith("io/netty/")));
            assertFalse(client.stream().anyMatch(entry -> entry.getName().startsWith("META-INF/native/")));
        }
    }

    @Test
    public void publishedVersionMatchesManifestAndHeartbeat() throws Exception {
        String version = System.getProperty("client.version");
        assertNotNull(version);
        assertEquals(version, Cat.class.getPackage().getImplementationVersion());
        assertEquals(version, ApplicationEnvironment.VERSION);
        assertEquals(version, new StaticInfoCollector().getProperties().get("java.cat.version"));

        Properties coordinates = new Properties();
        try (var input = Cat.class.getResourceAsStream("/META-INF/maven/com.dianping.cat/cat-client/pom.properties")) {
            assertNotNull(input);
            coordinates.load(input);
        }
        assertEquals("com.dianping.cat", coordinates.getProperty("groupId"));
        assertEquals("cat-client", coordinates.getProperty("artifactId"));
        assertEquals(version, coordinates.getProperty("version"));
    }

    @Test
    public void standaloneApplicationSendsTransactionWithChildEvent() throws Exception {
        String runtime = Files.readString(Path.of("target/runtime.txt")).trim();
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Path log = Path.of("target/client-probe.log");
        Process probe = new ProcessBuilder(java, "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", "target/classes" + File.pathSeparator + runtime, "ClientProbe")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue("Client probe timed out", probe.waitFor(30, TimeUnit.SECONDS));
            assertEquals(Files.readString(log), 0, probe.exitValue());
        } finally {
            probe.destroyForcibly();
        }
    }

    @Test
    public void loggingAdaptersLoadAndLog4jDiscoversItsPlugin() {
        new CatAppender().close();
        CatLogbackAppender logback = new CatLogbackAppender();
        logback.start();
        assertTrue(logback.isStarted());
        logback.stop();

        PluginManager plugins = new PluginManager("Core");
        plugins.collectPlugins();
        assertEquals(Log4j2Appender.class, plugins.getPluginType("CatAppender").getPluginClass());
        Log4j2Appender log4j = Log4j2Appender.createAppender("test", null, null, null);
        log4j.start();
        assertTrue(log4j.isStarted());
        log4j.stop();
    }

    @Test
    public void bootFilterTracesRequestsAndSkipsExcludedPaths() throws Exception {
        Cat.initializeByDomain("filter-probe", 1, 1, "127.0.0.1");
        FilterRegistrationBean<CatFilter> registration = new FilterRegistrationBean<>(new CatFilter());
        CatFilter filter = registration.getFilter();
        MockFilterConfig config = new MockFilterConfig();
        config.addInitParameter("exclude", "/health;/assets/*");
        filter.init(config);
        HttpStats.getAndReset();

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders");
        request.addHeader("X-CAT-TRACE-MODE", "true");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).sendError(404));
        assertEquals(404, response.getStatus());
        assertNotNull(response.getHeader("X-CAT-ROOT-ID"));
        assertEquals("127.0.0.1:1", response.getHeader("X-CAT-SERVER"));

        for (String path : new String[]{"/health", "/assets/logo.png"}) {
            MockHttpServletRequest excludedRequest = new MockHttpServletRequest("GET", path);
            excludedRequest.addHeader("X-CAT-TRACE-MODE", "true");
            MockHttpServletResponse excluded = new MockHttpServletResponse();
            filter.doFilter(excludedRequest, excluded, (req, res) -> {
                assertSame(excluded, res);
                excluded.setStatus(204);
            });
            assertEquals(204, excluded.getStatus());
            assertNull(excluded.getHeader("X-CAT-ROOT-ID"));
        }
        HttpStats stats = HttpStats.getAndReset();
        assertEquals(1, stats.getHttpCount());
        assertEquals(1, stats.getHttpStatus400Count());
        filter.destroy();
    }
}
