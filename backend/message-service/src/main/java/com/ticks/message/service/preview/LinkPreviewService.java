package com.ticks.message.service.preview;

import com.ticks.message.dto.response.LinkPreviewResponseDto;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

@Service
public class LinkPreviewService {
    private final OpenGraphClient client;
    private final ThreadPoolExecutor workers = new ThreadPoolExecutor(
            4, 4, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(32));
    private final Map<String, Entry> cache = new LinkedHashMap<>();

    public LinkPreviewService(OpenGraphClient client) {
        this.client = client;
    }

    public CompletableFuture<List<LinkPreviewResponseDto>> previews(String content) {
        var pending = MessageUrls.extract(content).stream().map(this::preview).toList();
        return CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new))
                .thenApply(ignored -> pending.stream().flatMap(future -> future.join().stream()).toList());
    }

    private synchronized CompletableFuture<Optional<LinkPreviewResponseDto>> preview(String url) {
        cache.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(Instant.now()));
        Entry existing = cache.get(url);
        if (existing != null) return existing.result();
        try {
            var result = CompletableFuture.supplyAsync(() -> client.fetch(url), workers)
                    .completeOnTimeout(Optional.empty(), 12, TimeUnit.SECONDS)
                    .exceptionally(exception -> Optional.empty());
            if (cache.size() >= 64) cache.remove(cache.keySet().iterator().next());
            cache.put(url, new Entry(result, Instant.now().plusSeconds(300)));
            return result;
        } catch (RejectedExecutionException exception) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
    }

    @PreDestroy
    public void close() {
        workers.shutdownNow();
    }

    private record Entry(CompletableFuture<Optional<LinkPreviewResponseDto>> result, Instant expiresAt) {}
}
