package com.ticks.file.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Short-lived URL that forces the file to be downloaded")
public record DownloadUrlResponse(

    @Schema(description = "Presigned URL with attachment disposition")
    String url
) {}
