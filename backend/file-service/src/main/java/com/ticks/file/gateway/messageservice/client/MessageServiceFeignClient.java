package com.ticks.file.gateway.messageservice.client;

import com.ticks.file.constant.ApiRoutes;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "message-service")
public interface MessageServiceFeignClient {

    @DeleteMapping(ApiRoutes.MESSAGE_SERVICE_MESSAGE_FILE_BY_ITEM)
    void removeMessageFilesByFileItem(@PathVariable("fileItemId") UUID fileItemId);
}
