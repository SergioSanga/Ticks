package com.ticks.file.dto.response;

import com.ticks.file.enums.FileTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "File or folder item details")
public record FileItemResponse(
        @Schema(description = "Item ID")
        UUID id,

        @Schema(description = "Workspace ID")
        UUID workspaceId,

        @Schema(description = "Parent folder ID")
        UUID parentId,

        @Schema(description = "Item type (FILE or FOLDER)")
        FileTypeEnum type,

        @Schema(description = "Item name", example = "document.pdf")
        String name,

        @Schema(description = "ID of the creating user")
        UUID createdBy,

        @Schema(description = "Whether the item is favorited")
        Boolean favorite,

        @Schema(description = "File size in bytes", example = "1024")
        Long fileSize,

        @Schema(description = "MIME type", example = "application/pdf")
        String mimeType,

        @Schema(description = "File download URL")
        String url,

        @Schema(description = "Thumbnail URL")
        String thumbnailUrl,

        @Schema(description = "File category")
        String category,

        @Schema(description = "Folder color", example = "#FF5733")
        String color,

        @Schema(description = "Folder icon")
        String icon,

        @Schema(description = "Creation timestamp")
        LocalDateTime createdAt,

        @Schema(description = "Last update timestamp")
        LocalDateTime updatedAt
) {}
