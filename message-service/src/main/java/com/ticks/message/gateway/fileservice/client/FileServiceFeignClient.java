package com.ticks.message.gateway.fileservice.client;

import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.gateway.fileservice.dto.response.FileItemDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "file-service")
public interface FileServiceFeignClient {

    @PostMapping(ApiRoutes.FILE_SERVICE_FILES_BATCH)
    List<FileItemDto> getFilesBatch(@RequestBody List<UUID> fileIds);
}
