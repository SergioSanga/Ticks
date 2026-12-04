package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.ToString;

public record RegisterRequest(
    @Schema(description = "Username (alphanumeric, hyphens, underscores)", example = "john_doe")
    @NotBlank
    @Size(min = 3, max = 50, message = "{validation.username.size}")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "{validation.username.pattern}")
    String username,

    @Schema(description = "User email", example = "user@ticks.com")
    @NotBlank
    @Email
    @Size(max = 255)
    String email,

    @Schema(description = "Password (min 8 characters)", example = "Test1234!")
    @NotBlank
    @Size(min = 8, max = 128, message = "{validation.password.size}")
    @ToString.Exclude
    String password,

    @Schema(description = "Display name", example = "John Doe")
    @NotBlank
    @Size(min = 2, max = 100, message = "{validation.name.size}")
    String name
) {}
