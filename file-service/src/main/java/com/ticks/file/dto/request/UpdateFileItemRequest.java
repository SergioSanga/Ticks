package com.ticks.file.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "File/folder update request")
public record UpdateFileItemRequest(
        @Schema(description = "Item name", example = "renamed-doc.pdf")
        @Size(max = 255) String name,

        @Schema(description = "Folder color", example = "#FF5733")
        String color,

        @Schema(description = "Folder icon")
        String icon,

        @Schema(description = "Favorite status")
        Boolean favorite
) {}
