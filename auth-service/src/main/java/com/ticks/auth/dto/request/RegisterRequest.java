package com.ticks.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "Username must be alphanumeric and may contain _ or -")
    String username,

    @NotBlank
    @Email
    String email,

    @NotBlank
    @Size(min = 8, message = "Password must be at least 8 characters")
    String password,

    @NotBlank
    String name
) {}
