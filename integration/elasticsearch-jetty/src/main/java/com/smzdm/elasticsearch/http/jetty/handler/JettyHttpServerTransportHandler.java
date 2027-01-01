package com.smzdm.elasticsearch.http.jetty.handler;

import com.dianping.cat.Cat;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.message.Transaction;
import com.smzdm.elasticsearch.http.jetty.HttpServerRestChannel;
import com.smzdm.elasticsearch.http.jetty.HttpServerRestRequest;
import com.smzdm.elasticsearch.http.jetty.JettyHttpServerTransport;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.handler.AbstractHandler;
import org.elasticsearch.common.Classes;
import org.elasticsearch.common.lang3.StringUtils;
import org.elasticsearch.common.logging.ESLogger;
import org.elasticsearch.common.logging.Loggers;
import org.elasticsearch.http.HttpServerAdapter;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author zhengwen.zhu
 */
public class JettyHttpServerTransportHandler extends AbstractHandler {

    private volatile JettyHttpServerTransport transport;

    protected volatile ESLogger logger;

    @Override
    protected void doStart() throws Exception {
        super.doStart();
        Server server = getServer();
        // JettyHttpServerTransport can be either set explicitly in jetty.xml or obtained from server
        if (transport == null) {
            JettyHttpServerTransport transport = (JettyHttpServerTransport) server.getAttribute(JettyHttpServerTransport.TRANSPORT_ATTRIBUTE);
            if (transport == null) {
                throw new IllegalArgumentException("Transport is not specified");
            }
            setTransport(transport);
        }
    }

    @Override
    protected void doStop() throws Exception {
        this.transport = null;
        this.logger = null;
        super.doStop();
    }

    public void handle(String target, Request baseRequest, HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {

        Transaction t = logCatTransaction(request, response);

        HttpServerAdapter adapter = getTransport().httpServerAdapter();
        HttpServerRestRequest restRequest = new HttpServerRestRequest(request);
        HttpServerRestChannel restChannel = new HttpServerRestChannel(restRequest, response);
        try {
            adapter.dispatchRequest(restRequest, restChannel);
            restChannel.await();

            t.setStatus(Transaction.SUCCESS);
        } catch (InterruptedException e) {
            Logger.getLogger(JettyHttpServerTransportHandler.class.getName()).log(Level.WARNING, "JettyHttpServerTransportHandler.handle interrupted.", e);
            t.setStatus(e);
            throw new ServletException("failed to dispatch request", e);
        } catch (Exception e) {
            Logger.getLogger(JettyHttpServerTransportHandler.class.getName()).log(Level.WARNING, "dispatchRequest failed in JettyHttpServerTransportHandler.handle.", e);
            t.setStatus(e);
            throw new IOException("failed to dispatch request", e);
        } finally {
            t.complete();
        }
        if (restChannel.sendFailure() != null) {
            throw restChannel.sendFailure();
        }
    }


    public JettyHttpServerTransport getTransport() {
        return transport;
    }

    public void setTransport(JettyHttpServerTransport transport) {
        this.transport = transport;
        this.logger = Loggers.getLogger(buildClassLoggerName(getClass()), transport.settings());
    }

    private static String buildClassLoggerName(Class clazz) {
        return Classes.getPackageName(clazz);
    }

    private Transaction logCatTransaction(HttpServletRequest request, HttpServletResponse response) {
        Transaction t;
        String uri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        String callerDomain = request.getHeader("_catCallerDomain");
        String callerMethod = request.getHeader("_catCallerMethod");
        if (StringUtils.isNotBlank(callerDomain) && StringUtils.isNotBlank(callerMethod)) {
            t = Cat.newTransaction("Service", callerMethod);
            Cat.logEvent("Service.client", request.getRemoteAddr());
            Cat.logEvent("Service.app", callerDomain);

            ConfigureManager config = Cat.getBootstrap().getComponentContext().lookup(ConfigureManager.class);
            response.setHeader("_catServerDomain", config.getDomain());
            response.setHeader("_catServer", config.getHost().getIp());
        } else if (uri.contains("_search")) {
            String name = simpleUrl(uri);
            t = Cat.newTransaction("URL", name);
        } else if (uri.startsWith("/_")) {
            String name = simpleUrl(uri);
            t = Cat.newTransaction("ES", name);
        } else {
            String name = simpleUrl(uri);
            t = Cat.newTransaction("Index", name);
        }
        t.addData(uri + (request.getQueryString() == null ? "" : "?" + request.getQueryString()));
        Cat.PropertyContext context = new Cat.PropertyContext(request);
        addLegacyHeader(context, request, Cat.PropertyContext.ROOT_ID, "_catRootMessageId");
        addLegacyHeader(context, request, Cat.PropertyContext.PARENT_ID, "_catParentMessageId");
        addLegacyHeader(context, request, Cat.PropertyContext.CHILD_ID, "_catChildMessageId");
        Cat.logRemoteCallServer(context);

        return t;
    }

    private String simpleUrl(String url) {
        int idx = simpleUrlIndex(url);
        if (idx > -1) {
            return url.substring(0, idx);
        } else {
            return url;
        }
    }

    private int simpleUrlIndex(String str) {
        int count = 0;
        for (int i = 0; i < str.length(); i++) {
            if ('/' == str.charAt(i)) {
                count++;
            }
            if (count == 3) {
                return i;
            }

            if ('?' == str.charAt(i)) {
                return i;
            }


        }

        return -1;
    }

    private static void addLegacyHeader(Cat.PropertyContext context, HttpServletRequest request, String key, String legacyKey) {
        if (request.getHeader(key) == null) {
            context.addProperty(key, request.getHeader(legacyKey));
        }
    }
}
