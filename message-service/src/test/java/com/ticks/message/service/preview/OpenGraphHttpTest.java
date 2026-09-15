package com.ticks.message.service.preview;

import static org.junit.jupiter.api.Assertions.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.hc.client5.http.HttpRoute;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.HttpHost;
import org.junit.jupiter.api.Test;

class OpenGraphHttpTest {
    @Test
    void followsPublicRedirectsAndReleasesConnectionsUsingRealHttp() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var calls = new AtomicInteger();
        server.createContext("/", exchange -> {
            calls.incrementAndGet();
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/private")) {
                exchange.getResponseHeaders().add("Location", "http://127.0.0.1/secret");
            } else if (path.equals("/redirect")) {
                exchange.getResponseHeaders().add("Location", "https://8.8.8.8/page");
            }
            byte[] body = "<meta property='og:title' content='Real HTTP preview'>".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(path.equals("/page") ? 200 : 302, body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        server.start();
        // Route test requests to an isolated fixture while keeping the production URL policy intact.
        var http = HttpClients.custom().disableRedirectHandling()
                .setRoutePlanner((target, context) -> new HttpRoute(
                        new HttpHost("http", "127.0.0.1", server.getAddress().getPort())))
                .build();
        try (var client = new OpenGraphClient(http)) {
            assertEquals("Real HTTP preview", client.fetch("https://8.8.8.8/redirect").orElseThrow().title());
            assertEquals(2, calls.get());
            assertTrue(client.fetch("https://8.8.8.8/private").isEmpty());
            assertEquals(3, calls.get());
        } finally {
            server.stop(0);
        }
    }
}
