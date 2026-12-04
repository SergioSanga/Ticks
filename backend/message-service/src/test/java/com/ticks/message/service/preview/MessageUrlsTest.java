package com.ticks.message.service.preview;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class MessageUrlsTest {
    @Test
    void extractsUniqueUrlsWithoutSurroundingPunctuation() {
        assertEquals(List.of("https://example.com/a_(b)", "HTTP://example.org/?q=1&x=2"),
                MessageUrls.extract("(https://example.com/a_(b)). https://example.com/a_(b) HTTP://example.org/?q=1&x=2!"));
    }

    @Test
    void boundsWorkAndIgnoresNonHttpSchemes() {
        assertEquals(3, MessageUrls.extract("https://a.com https://b.com https://c.com https://d.com").size());
        assertTrue(MessageUrls.extract(null).isEmpty());
        assertTrue(MessageUrls.extract("javascript:alert(1) file:///etc/passwd").isEmpty());
    }
}
