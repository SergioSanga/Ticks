package com.ticks.file.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(description = "Folder creation request")
public record CreateFolderRequest(
        @Schema(description = "Folder name", example = "Documents")
        @NotBlank @Size(max = 255) String name,

        @Schema(description = "Parent folder ID (null for root)")
        UUID parentId,

        @Schema(description = "Folder color", example = "#FF5733")
        String color,

        @Schema(description = "Folder icon")
        String icon
) {}
