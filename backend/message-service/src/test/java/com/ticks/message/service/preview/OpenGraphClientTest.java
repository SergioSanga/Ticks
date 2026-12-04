package com.ticks.message.service.preview;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.message.BasicClassicHttpResponse;
import org.junit.jupiter.api.Test;

class OpenGraphClientTest {
    @Test
    void readsOpenGraphAndProxiesImageWithoutExternalBrowserRequests() throws Exception {
        CloseableHttpClient http = mock(CloseableHttpClient.class);
        stub(http, "<meta content='Title &amp; more' property='og:title'>"
                + "<meta property='og:description' content='Description'>"
                + "<meta property='og:image' content='/cover.png'>", "text/html", 200);
        try (var ignored = new ClientScope(new OpenGraphClient(http))) {
            var preview = ignored.client.fetch("https://8.8.8.8/page").orElseThrow();
            assertEquals("Title & more", preview.title());
            assertEquals("Description", preview.description());
            assertTrue(preview.image().startsWith("data:image/png;base64,"));
        }
    }

    @Test
    void privatePageAndPrivateImageNeverReachHttpClient() throws Exception {
        CloseableHttpClient http = mock(CloseableHttpClient.class);
        stub(http, "<meta property='og:title' content='Public'><meta property='og:image' content='http://127.0.0.1/secret'>", "text/html", 200);
        try (var scope = new ClientScope(new OpenGraphClient(http))) {
            assertTrue(scope.client.fetch("http://169.254.169.254/latest/meta-data").isEmpty());
            verifyNoInteractions(http);
            assertNull(scope.client.fetch("https://8.8.8.8/page").orElseThrow().image());
            verify(http, times(1)).executeOpen(isNull(), any(HttpGet.class), isNull());
        }
    }

    @Test
    void fallsBackForNonHtmlMissingMetadataAndOversizedPages() throws Exception {
        for (String type : new String[]{"application/json", "text/html"}) {
            CloseableHttpClient http = mock(CloseableHttpClient.class);
            stub(http, "<title>No Open Graph</title>", type, 200);
            try (var scope = new ClientScope(new OpenGraphClient(http))) {
                assertTrue(scope.client.fetch("https://8.8.8.8").isEmpty());
            }
        }
        CloseableHttpClient http = mock(CloseableHttpClient.class);
        stub(http, "x".repeat(512 * 1024 + 1), "text/html", 200);
        try (var scope = new ClientScope(new OpenGraphClient(http))) {
            assertTrue(scope.client.fetch("https://8.8.8.8").isEmpty());
        }
    }

    @Test
    void blocksRedirectToPrivateNetwork() throws Exception {
        CloseableHttpClient http = mock(CloseableHttpClient.class);
        when(http.executeOpen(isNull(), any(HttpGet.class), isNull())).thenAnswer(invocation -> {
            var response = new BasicClassicHttpResponse(302);
            response.setHeader("Location", "http://127.0.0.1/admin");
            return response;
        });
        try (var scope = new ClientScope(new OpenGraphClient(http))) {
            assertTrue(scope.client.fetch("https://8.8.8.8").isEmpty());
            verify(http, times(1)).executeOpen(isNull(), any(HttpGet.class), isNull());
        }
    }

    private void stub(CloseableHttpClient http, String html, String type, int status) throws IOException {
        when(http.executeOpen(isNull(), any(HttpGet.class), isNull())).thenAnswer(invocation -> {
            HttpGet request = invocation.getArgument(1);
            var response = new BasicClassicHttpResponse(status);
            boolean image = request.getRequestUri().endsWith("/cover.png");
            byte[] bytes = image ? new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0} : html.getBytes(StandardCharsets.UTF_8);
            response.setEntity(new ByteArrayEntity(bytes, ContentType.parse(image ? "image/png" : type)));
            return response;
        });
    }

    private record ClientScope(OpenGraphClient client) implements AutoCloseable {
        @Override public void close() throws IOException { client.close(); }
    }
}
