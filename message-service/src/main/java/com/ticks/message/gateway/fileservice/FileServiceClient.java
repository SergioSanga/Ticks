package com.ticks.message.gateway.fileservice;

import com.ticks.message.gateway.fileservice.dto.response.FileItemDto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface FileServiceClient {
    Map<UUID, FileItemDto> getFilesBatch(List<UUID> fileIds);
}
