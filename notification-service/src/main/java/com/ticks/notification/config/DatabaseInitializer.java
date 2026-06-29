package com.ticks.notification.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseInitializer {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private static final String[] COLLECTIONS = {
            "notifications",
            "notification_preferences",
            "notification_keywords",
            "muted_channels",
            "muted_threads",
            "do_not_disturb"
    };

    private final MongoTemplate mongoTemplate;

    public DatabaseInitializer(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @PostConstruct
    public void initialize() {
        for (String name : COLLECTIONS) {
            if (!mongoTemplate.collectionExists(name)) {
                mongoTemplate.createCollection(name);
                log.info("Created MongoDB collection: {}", name);
            }
        }
    }
}
