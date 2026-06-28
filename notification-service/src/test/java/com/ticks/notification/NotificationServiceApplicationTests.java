package com.ticks.notification;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Disabled("Flapdoodle embedded MongoDB cannot start on this platform — test in Docker instead")
class NotificationServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
