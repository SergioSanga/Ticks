package com.ticks.message.gateway.aiservice.client;

import com.ticks.message.gateway.aiservice.dto.request.AiSearchRequest;
import com.ticks.message.gateway.aiservice.dto.request.AiSummarizeRequest;
import com.ticks.message.gateway.aiservice.dto.response.AiSearchResponse;
import com.ticks.message.gateway.aiservice.dto.response.AiSummarizeResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ai-service", url = "${application.ai.base-url}")
public interface AiServiceFeignClient {

    @PostMapping("/v1/ai/search")
    AiSearchResponse search(@RequestBody AiSearchRequest request);

    @PostMapping("/v1/ai/summarize")
    AiSummarizeResponse summarize(@RequestBody AiSummarizeRequest request);
}
