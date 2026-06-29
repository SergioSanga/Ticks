package com.ticks.file.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateFileItemRequest(
        @Size(max = 255) String name,
        String color,
        String icon,
        Boolean favorite
) {}
