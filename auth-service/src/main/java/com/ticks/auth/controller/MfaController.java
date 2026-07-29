package com.ticks.auth.controller;

import com.ticks.auth.command.input.EnableMfaInput;
import com.ticks.auth.command.mfa.DisableMfaCommand;
import com.ticks.auth.command.mfa.EnableMfaCommand;
import com.ticks.auth.command.mfa.GetMfaStatusCommand;
import com.ticks.auth.command.mfa.SendMfaCodeCommand;
import com.ticks.auth.command.mfa.VerifyMfaCommand;
import com.ticks.auth.config.OpenApiConfig;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.MfaEnableRequest;
import com.ticks.auth.dto.request.MfaSendCodeRequest;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.dto.transfer.AuthenticatedUser;
import com.ticks.auth.i18n.MessageManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.MFA)
@Tag(name = "MFA", description = "Multi-factor authentication endpoints")
public class MfaController {

    private final SendMfaCodeCommand sendMfaCodeCommand;
    private final VerifyMfaCommand verifyMfaCommand;
    private final GetMfaStatusCommand getMfaStatusCommand;
    private final EnableMfaCommand enableMfaCommand;
    private final DisableMfaCommand disableMfaCommand;
    private final MessageManager messageManager;

    public MfaController(
            SendMfaCodeCommand sendMfaCodeCommand,
            VerifyMfaCommand verifyMfaCommand,
            GetMfaStatusCommand getMfaStatusCommand,
            EnableMfaCommand enableMfaCommand,
            DisableMfaCommand disableMfaCommand,
            MessageManager messageManager) {
        this.sendMfaCodeCommand = sendMfaCodeCommand;
        this.verifyMfaCommand = verifyMfaCommand;
        this.getMfaStatusCommand = getMfaStatusCommand;
        this.enableMfaCommand = enableMfaCommand;
        this.disableMfaCommand = disableMfaCommand;
        this.messageManager = messageManager;
    }

    @PostMapping(ApiRoutes.SEND_CODE)
    @Operation(summary = "Send MFA code to email")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Code sent successfully"),
        @ApiResponse(responseCode = "403", description = "Cannot send code for another user"),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public ResponseEntity<MfaSendCodeResponse> sendCode(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody MfaSendCodeRequest request) {
        if (!request.userId().equals(user.id().toString())) {
            throw new AccessDeniedException("error.mfa.not_owner");
        }
        return ResponseEntity.ok(sendMfaCodeCommand.execute(request));
    }

    @PostMapping(ApiRoutes.VERIFY)
    @Operation(summary = "Verify MFA code")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Code verified successfully"),
        @ApiResponse(responseCode = "401", description = "Invalid or expired code")
    })
    public ResponseEntity<MfaVerifyResponse> verify(@Valid @RequestBody MfaVerifyRequest request) {
        MfaVerifyResponse response = verifyMfaCommand.execute(request);
        HttpStatus status = response.valid() ? HttpStatus.OK : HttpStatus.UNAUTHORIZED;
        String error = response.error() == null ? null
                : messageManager.getMessage(response.error());
        return ResponseEntity.status(status).body(new MfaVerifyResponse(response.valid(), response.userId(), error));
    }

    @GetMapping(ApiRoutes.STATUS)
    @Operation(summary = "Get MFA enabled status")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "MFA status returned")
    })
    public ResponseEntity<MfaStatusResponse> status(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(getMfaStatusCommand.execute(user.id()));
    }

    @PostMapping(ApiRoutes.ENABLE)
    @Operation(summary = "Enable MFA for the authenticated user")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "MFA enabled successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<MfaStatusResponse> enable(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody MfaEnableRequest request) {
        return ResponseEntity.ok(enableMfaCommand.execute(new EnableMfaInput(user.id(), user.email(), request.email())));
    }

    @PostMapping(ApiRoutes.DISABLE)
    @Operation(summary = "Disable MFA for the authenticated user")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "MFA disabled successfully")
    })
    public ResponseEntity<Void> disable(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user) {
        disableMfaCommand.execute(user.id());
        return ResponseEntity.noContent().build();
    }
}
