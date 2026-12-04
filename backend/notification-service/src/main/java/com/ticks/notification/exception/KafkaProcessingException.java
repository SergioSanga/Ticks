package com.ticks.notification.exception;

public class KafkaProcessingException extends RuntimeException {

    private final String topic;
    private final String key;

    public KafkaProcessingException(String message, String topic, String key) {
        super(message);
        this.topic = topic;
        this.key = key;
    }

    public KafkaProcessingException(String message, String topic, String key, Throwable cause) {
        super(message, cause);
        this.topic = topic;
        this.key = key;
    }

    public String getTopic() {
        return topic;
    }

    public String getKey() {
        return key;
    }
}
