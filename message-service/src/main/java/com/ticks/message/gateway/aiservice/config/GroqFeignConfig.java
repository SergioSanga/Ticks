package com.ticks.message.gateway.aiservice.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class GroqFeignConfig {

    @Bean
    public RequestInterceptor groqAuthInterceptor(@Value("${application.ai.groq.api-key:}") String apiKey) {
        return template -> template.header("Authorization", "Bearer " + apiKey);
    }
}
