package com.ticks.message.service.preview;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ticks.message.dto.response.LinkPreviewResponseDto;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class LinkPreviewServiceTest {
    @Test
    void loadsAsynchronouslyAndDeduplicatesInFlightRequests() throws Exception {
        OpenGraphClient client = mock(OpenGraphClient.class);
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        String url = "https://example.com";
        when(client.fetch(url)).thenAnswer(invocation -> {
            started.countDown();
            release.await(2, TimeUnit.SECONDS);
            return Optional.of(new LinkPreviewResponseDto(url, "Title", "Description", null));
        });
        LinkPreviewService service = new LinkPreviewService(client);
        try {
            var first = service.previews(url);
            assertTrue(started.await(1, TimeUnit.SECONDS));
            assertFalse(first.isDone());
            var second = service.previews(url);
            release.countDown();
            assertEquals(first.get(2, TimeUnit.SECONDS), second.get(2, TimeUnit.SECONDS));
            assertEquals(1, first.join().size());
            verify(client, times(1)).fetch(url);
        } finally {
            release.countDown();
            service.close();
        }
    }

    @Test
    void failedLinksDoNotHideSuccessfulPreviews() throws Exception {
        OpenGraphClient client = mock(OpenGraphClient.class);
        when(client.fetch("https://invalid.test")).thenThrow(new IllegalStateException());
        when(client.fetch("https://example.com"))
                .thenReturn(Optional.of(new LinkPreviewResponseDto("https://example.com", "Title", "", null)));
        LinkPreviewService service = new LinkPreviewService(client);
        try {
            assertEquals(1, service.previews("https://invalid.test https://example.com").get(2, TimeUnit.SECONDS).size());
        } finally {
            service.close();
        }
    }
}
