package com.ticks.message.gateway.aiservice.client;

import com.ticks.message.gateway.aiservice.config.GroqFeignConfig;
import com.ticks.message.gateway.aiservice.dto.groq.GroqChatRequest;
import com.ticks.message.gateway.aiservice.dto.groq.GroqChatResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "groq", url = "${application.ai.groq.base-url}", configuration = GroqFeignConfig.class)
public interface GroqFeignClient {

    @PostMapping("/chat/completions")
    GroqChatResponse chat(@RequestBody GroqChatRequest request);
}
