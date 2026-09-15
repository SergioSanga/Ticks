package com.ticks.message.service.preview;

import com.ticks.message.dto.response.LinkPreviewResponseDto;
import jakarta.annotation.PreDestroy;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.Timeout;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
public class OpenGraphClient implements AutoCloseable {
    private static final int MAX_HTML_BYTES = 512 * 1024;
    private static final int MAX_IMAGE_BYTES = 256 * 1024;
    private final PublicUrlPolicy policy = new PublicUrlPolicy();
    private final ScheduledExecutorService deadlines = Executors.newSingleThreadScheduledExecutor();
    private final CloseableHttpClient http;

    public OpenGraphClient() {
        var connections = PoolingHttpClientConnectionManagerBuilder.create()
                .setDnsResolver(policy)
                .setMaxConnTotal(4).setMaxConnPerRoute(2)
                .setDefaultConnectionConfig(ConnectionConfig.custom()
                        .setConnectTimeout(Timeout.ofSeconds(2))
                        .setSocketTimeout(Timeout.ofSeconds(3)).build()).build();
        http = HttpClients.custom().setConnectionManager(connections)
                .disableRedirectHandling().disableAutomaticRetries().disableCookieManagement()
                .disableContentCompression()
                .setDefaultRequestConfig(RequestConfig.custom()
                        .setConnectionRequestTimeout(Timeout.ofSeconds(1))
                        .setResponseTimeout(Timeout.ofSeconds(3)).build())
                .setUserAgent("Ticks-LinkPreview/1.0").build();
    }

    OpenGraphClient(CloseableHttpClient http) {
        this.http = http;
    }

    public Optional<LinkPreviewResponseDto> fetch(String url) {
        try {
            Resource page = get(policy.validate(url), MAX_HTML_BYTES, false);
            if (!page.type().equals("text/html") && !page.type().equals("application/xhtml+xml")) {
                return Optional.empty();
            }
            Document document = Jsoup.parse(new ByteArrayInputStream(page.bytes()), null, page.uri().toString());
            String title = metadata(document, "og:title", 300);
            String description = metadata(document, "og:description", 1000);
            String imageUrl = metadata(document, "og:image", 2048);
            if (title.isBlank() && description.isBlank() && imageUrl.isBlank()) return Optional.empty();
            String image = imageUrl.isBlank() ? null : fetchImage(page.uri(), imageUrl);
            if (title.isBlank() && description.isBlank() && image == null) return Optional.empty();
            return Optional.of(new LinkPreviewResponseDto(url, title, description, image));
        } catch (IOException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private String fetchImage(URI baseUri, String imageUrl) {
        try {
            URI uri = baseUri.resolve(imageUrl);
            Resource image = get(policy.validate(uri.toString()), MAX_IMAGE_BYTES, true);
            byte[] bytes = image.bytes();
            boolean png = image.type().equals("image/png") && bytes.length > 8
                    && bytes[0] == (byte) 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
            boolean jpeg = image.type().equals("image/jpeg") && bytes.length > 3
                    && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8 && bytes[2] == (byte) 0xff;
            if (!png && !jpeg) return null;
            return "data:" + image.type() + ";base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (IOException | IllegalArgumentException exception) {
            return null;
        }
    }

    private Resource get(URI uri, int limit, boolean image) throws IOException {
        return get(uri, limit, image, 0);
    }

    private Resource get(URI uri, int limit, boolean image, int redirects) throws IOException {
        HttpGet request = new HttpGet(policy.validate(uri.toString()));
        request.setHeader("Accept", image ? "image/png,image/jpeg" : "text/html,application/xhtml+xml");
        var deadline = deadlines.schedule(request::cancel, 5, TimeUnit.SECONDS);
        URI destination;
        try (var response = http.executeOpen(null, request, null)) {
            int status = response.getCode();
            var location = response.getFirstHeader("Location");
            if (status >= 300 && status < 400 && location != null) {
                if (redirects >= 3) throw new IOException("Too many preview redirects");
                destination = policy.validate(uri.resolve(location.getValue()).toString());
            } else {
                var entity = response.getEntity();
                if (status != 200 || entity == null || entity.getContentLength() > limit) {
                    throw new IOException("Preview unavailable");
                }
                String type = Optional.ofNullable(entity.getContentType()).orElse("")
                        .split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
                try (var body = entity.getContent()) {
                    byte[] bytes = body.readNBytes(limit + 1);
                    if (bytes.length > limit) throw new IOException("Preview too large");
                    return new Resource(uri, type, bytes);
                }
            }
        } finally {
            request.cancel();
            deadline.cancel(false);
        }
        return get(destination, limit, image, redirects + 1);
    }

    static String metadata(Document document, String property, int limit) {
        Element element = document.selectFirst("meta[property='" + property + "'],meta[name='" + property + "']");
        String value = element == null ? "" : element.attr("content").strip();
        return value.substring(0, Math.min(value.length(), limit));
    }

    @PreDestroy
    @Override
    public void close() throws IOException {
        deadlines.shutdownNow();
        http.close();
    }

    private record Resource(URI uri, String type, byte[] bytes) {}
}
