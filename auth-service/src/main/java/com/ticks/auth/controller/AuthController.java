package com.ticks.auth.controller;

import com.ticks.auth.command.auth.ForgotPasswordCommand;
import com.ticks.auth.command.auth.GoogleLoginCommand;
import com.ticks.auth.command.auth.LoginCommand;
import com.ticks.auth.command.auth.CompleteMfaLoginCommand;
import com.ticks.auth.command.auth.ResendMfaLoginCommand;
import com.ticks.auth.dto.request.MfaLoginChallengeRequest;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.command.auth.LogoutCommand;
import com.ticks.auth.command.auth.RefreshCommand;
import com.ticks.auth.command.auth.RegisterCommand;
import com.ticks.auth.command.auth.ResendVerificationCommand;
import com.ticks.auth.command.auth.ResetPasswordCommand;
import com.ticks.auth.command.auth.VerifyEmailCommand;
import com.ticks.auth.command.auth.VerifyResetCodeCommand;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.dto.request.GoogleAuthRequest;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.request.LogoutRequest;
import com.ticks.auth.dto.request.RefreshTokenRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.request.ResendVerificationRequest;
import com.ticks.auth.dto.request.ResetPasswordRequest;
import com.ticks.auth.dto.request.VerifyEmailRequest;
import com.ticks.auth.dto.request.VerifyResetCodeRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.dto.response.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.AUTH)
@Tag(name = "Authentication", description = "Public authentication endpoints")
public class AuthController {

    private final RegisterCommand registerCommand;
    private final LoginCommand loginCommand;
    private final GoogleLoginCommand googleLoginCommand;
    private final RefreshCommand refreshCommand;
    private final LogoutCommand logoutCommand;
    private final ForgotPasswordCommand forgotPasswordCommand;
    private final VerifyResetCodeCommand verifyResetCodeCommand;
    private final ResetPasswordCommand resetPasswordCommand;
    private final VerifyEmailCommand verifyEmailCommand;
    private final ResendVerificationCommand resendVerificationCommand;
    private final CompleteMfaLoginCommand completeMfaLoginCommand;
    private final ResendMfaLoginCommand resendMfaLoginCommand;

    public AuthController(
            RegisterCommand registerCommand,
            LoginCommand loginCommand,
            GoogleLoginCommand googleLoginCommand,
            RefreshCommand refreshCommand,
            LogoutCommand logoutCommand,
            ForgotPasswordCommand forgotPasswordCommand,
            VerifyResetCodeCommand verifyResetCodeCommand,
            ResetPasswordCommand resetPasswordCommand,
            VerifyEmailCommand verifyEmailCommand,
            ResendVerificationCommand resendVerificationCommand,
            CompleteMfaLoginCommand completeMfaLoginCommand,
            ResendMfaLoginCommand resendMfaLoginCommand) {
        this.registerCommand = registerCommand;
        this.loginCommand = loginCommand;
        this.googleLoginCommand = googleLoginCommand;
        this.refreshCommand = refreshCommand;
        this.logoutCommand = logoutCommand;
        this.forgotPasswordCommand = forgotPasswordCommand;
        this.verifyResetCodeCommand = verifyResetCodeCommand;
        this.resetPasswordCommand = resetPasswordCommand;
        this.verifyEmailCommand = verifyEmailCommand;
        this.resendVerificationCommand = resendVerificationCommand;
        this.completeMfaLoginCommand = completeMfaLoginCommand;
        this.resendMfaLoginCommand = resendMfaLoginCommand;
    }

    @PostMapping(ApiRoutes.REGISTER)
    @Operation(summary = "Register new user")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "User registered successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "409", description = "Username already in use")
    })
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registerCommand.execute(request));
    }

    @PostMapping(ApiRoutes.LOGIN)
    @Operation(summary = "Login with email and password")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login successful, returns JWT tokens"),
        @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(loginCommand.execute(request));
    }

    @PostMapping("/login/mfa")
    public ResponseEntity<AuthResponse> completeMfa(@Valid @RequestBody MfaVerifyRequest request) {
        return ResponseEntity.ok(completeMfaLoginCommand.execute(request));
    }

    @PostMapping("/login/mfa/resend")
    public ResponseEntity<AuthResponse> resendMfa(@Valid @RequestBody MfaLoginChallengeRequest request) {
        return ResponseEntity.ok(resendMfaLoginCommand.execute(request));
    }

    @PostMapping(ApiRoutes.OAUTH2_GOOGLE)
    @Operation(summary = "Login or sign up with a Google ID token")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Authentication successful, returns JWT tokens"),
        @ApiResponse(responseCode = "400", description = "Missing token"),
        @ApiResponse(responseCode = "401", description = "Invalid Google token or unverified email"),
        @ApiResponse(responseCode = "502", description = "Google signing keys unavailable")
    })
    public ResponseEntity<AuthResponse> loginWithGoogle(@Valid @RequestBody GoogleAuthRequest request) {
        return ResponseEntity.ok(googleLoginCommand.execute(request));
    }

    @PostMapping(ApiRoutes.REFRESH)
    @Operation(summary = "Refresh access token using refresh token")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tokens refreshed successfully"),
        @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")
    })
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(refreshCommand.execute(request));
    }

    @PostMapping(ApiRoutes.LOGOUT)
    @Operation(summary = "Logout and invalidate refresh token")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Logged out successfully"),
        @ApiResponse(responseCode = "401", description = "Invalid token")
    })
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        logoutCommand.execute(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(ApiRoutes.FORGOT_PASSWORD)
    @Operation(summary = "Request password reset code via email")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Reset code sent (if email exists)")
    })
    public ResponseEntity<ResetChallengeResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(forgotPasswordCommand.execute(request));
    }

    @PostMapping(ApiRoutes.VERIFY_RESET_CODE)
    @Operation(summary = "Verify password reset code")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Code verified successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid or expired code")
    })
    public ResponseEntity<Void> verifyResetCode(@Valid @RequestBody VerifyResetCodeRequest request) {
        verifyResetCodeCommand.execute(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping(ApiRoutes.RESET_PASSWORD)
    @Operation(summary = "Complete password reset with verified code")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Password reset successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid or expired challenge")
    })
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        resetPasswordCommand.execute(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping(ApiRoutes.VERIFY_EMAIL)
    @Operation(summary = "Verify email address with token")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Email verified successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid or expired token")
    })
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        verifyEmailCommand.execute(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping(ApiRoutes.RESEND_VERIFICATION)
    @Operation(summary = "Resend verification email")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Verification email sent"),
        @ApiResponse(responseCode = "429", description = "Too many requests")
    })
    public ResponseEntity<Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        resendVerificationCommand.execute(request);
        return ResponseEntity.ok().build();
    }
}
