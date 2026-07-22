package com.ticks.message.gateway.fileservice;

import com.ticks.message.gateway.fileservice.client.FileServiceFeignClient;
import com.ticks.message.gateway.fileservice.dto.response.FileItemDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class FileServiceClientImpl implements FileServiceClient {

    private final FileServiceFeignClient feignClient;

    public FileServiceClientImpl(FileServiceFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    @Override
    public Map<UUID, FileItemDto> getFilesBatch(List<UUID> fileIds) {
        log.debug("Fetching {} file(s) from file-service", fileIds.size());
        return feignClient.getFilesBatch(fileIds).stream()
                .collect(Collectors.toMap(FileItemDto::id, Function.identity()));
    }
}
