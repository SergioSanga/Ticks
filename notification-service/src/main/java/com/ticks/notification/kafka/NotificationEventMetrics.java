package com.ticks.notification.kafka;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventMetrics {

    private final MeterRegistry meterRegistry;

    public NotificationEventMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void consumed(String topic, String eventType) {
        counter("notification.kafka.events.consumed", topic, eventType).increment();
    }

    public void failed(String topic, String eventType) {
        counter("notification.kafka.events.failed", topic, eventType).increment();
    }

    public void retried(String topic) {
        Counter.builder("notification.kafka.events.retried")
                .tag("topic", topic)
                .register(meterRegistry)
                .increment();
    }

    public void sentToDlq(String topic) {
        Counter.builder("notification.kafka.events.dlq")
                .tag("topic", topic)
                .register(meterRegistry)
                .increment();
    }

    private Counter counter(String name, String topic, String eventType) {
        return Counter.builder(name)
                .tag("topic", topic)
                .tag("eventType", eventType == null ? "unknown" : eventType)
                .register(meterRegistry);
    }
}
