package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Enables email MFA for the authenticated user. Codes always go to the registered address.")
public record MfaEnableRequest() {}
