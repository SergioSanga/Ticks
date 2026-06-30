package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateUsernameRequest(
    @Schema(description = "New username (alphanumeric, hyphens, underscores)", example = "john_doe_new")
    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "{validation.username.pattern}")
    @Size(min = 3, max = 50, message = "{validation.username.size}")
    String username
) {}
