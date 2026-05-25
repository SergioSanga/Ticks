package com.ticks.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateUsernameRequest(
    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "Username must be alphanumeric and may contain _ or -")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    String username
) {}
