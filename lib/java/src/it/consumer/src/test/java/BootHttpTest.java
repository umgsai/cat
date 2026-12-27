import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.servlet.CatFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.Test;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.servlet.context.AnnotationConfigServletWebServerApplicationContext;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.Assert.*;

public class BootHttpTest {
    @Configuration(proxyBeanMethods = false)
    static class Application {
        @Bean
        TomcatServletWebServerFactory tomcat() throws IOException {
            var factory = new TomcatServletWebServerFactory(0);
            factory.setAddress(InetAddress.getByName("127.0.0.1"));
            return factory;
        }

        @Bean
        FilterRegistrationBean<CatFilter> catFilter() {
            var filter = new FilterRegistrationBean<>(new CatFilter());
            filter.addInitParameter("exclude", "/health");
            return filter;
        }

        @Bean
        ServletRegistrationBean<HttpServlet> orders() {
            return new ServletRegistrationBean<>(new HttpServlet() {
                @Override
                protected void doGet(HttpServletRequest request, HttpServletResponse response)
                        throws IOException, ServletException {
                    if ("/failure".equals(request.getRequestURI())) {
                        throw new ServletException("order failed");
                    }
                    response.getWriter().print("ok");
                }
            }, "/*");
        }
    }

    @Test(timeout = 45000)
    public void tracesRealRequestsAndReportsServletExceptions() throws Exception {
        try (ServerSocket listener = CatServer.listen(0)) {
            Cat.initializeByDomain("boot-http", listener.getLocalPort(), 1, "127.0.0.1");
            try (Socket peer = listener.accept();
                 var app = new AnnotationConfigServletWebServerApplicationContext(Application.class);
                 HttpClient client = HttpClient.newHttpClient()) {
                String url = "http://127.0.0.1:" + app.getWebServer().getPort();
                var response = get(client, url + "/orders");
                assertEquals(200, response.statusCode());
                assertEquals("ok", response.body());
                var success = CatServer.receive(peer, "/orders", "orders");
                assertEquals(response.headers().firstValue("X-CAT-ROOT-ID").orElseThrow(), success.getMessageId());
                assertEquals(Transaction.SUCCESS, success.getMessage().getStatus());
                var health = get(client, url + "/health");
                assertEquals(200, health.statusCode());
                assertTrue(health.headers().firstValue("X-CAT-ROOT-ID").isEmpty());
                var failure = get(client, url + "/failure");
                assertEquals(500, failure.statusCode());
                var failed = CatServer.receive(peer, "/failure", "failure");
                assertNotEquals(success.getMessageId(), failed.getMessageId());
                assertNotEquals(Transaction.SUCCESS, failed.getMessage().getStatus());
                assertTrue(((Transaction) failed.getMessage()).getChildren().stream()
                        .anyMatch(m -> m.getData().toString().contains("order failed")));
            }
        }
    }

    private HttpResponse<String> get(HttpClient client, String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                .header("X-CAT-TRACE-MODE", "true").GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
