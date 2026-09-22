package com.ticks.file.gateway.messageservice;

import com.ticks.file.gateway.messageservice.client.MessageServiceFeignClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class MessageServiceClientImpl implements MessageServiceClient {

    private final MessageServiceFeignClient feignClient;

    public MessageServiceClientImpl(MessageServiceFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    @Override
    public void removeMessageFilesByFileItem(UUID fileItemId) {
        try {
            feignClient.removeMessageFilesByFileItem(fileItemId);
        } catch (Exception e) {
            log.warn("Failed to detach file {} from messages", fileItemId, e);
        }
    }
}
