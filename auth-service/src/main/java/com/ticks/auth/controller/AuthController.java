package com.ticks.auth.controller;

import com.ticks.auth.command.auth.ForgotPasswordCommand;
import com.ticks.auth.command.auth.LoginCommand;
import com.ticks.auth.command.auth.LogoutCommand;
import com.ticks.auth.command.auth.RefreshCommand;
import com.ticks.auth.command.auth.RegisterCommand;
import com.ticks.auth.command.auth.ResetPasswordCommand;
import com.ticks.auth.command.auth.VerifyResetCodeCommand;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.request.LogoutRequest;
import com.ticks.auth.dto.request.RefreshTokenRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.request.ResetPasswordRequest;
import com.ticks.auth.dto.request.VerifyResetCodeRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.dto.response.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.AUTH)
public class AuthController {

    private final RegisterCommand registerCommand;
    private final LoginCommand loginCommand;
    private final RefreshCommand refreshCommand;
    private final LogoutCommand logoutCommand;
    private final ForgotPasswordCommand forgotPasswordCommand;
    private final VerifyResetCodeCommand verifyResetCodeCommand;
    private final ResetPasswordCommand resetPasswordCommand;

    public AuthController(
            RegisterCommand registerCommand,
            LoginCommand loginCommand,
            RefreshCommand refreshCommand,
            LogoutCommand logoutCommand,
            ForgotPasswordCommand forgotPasswordCommand,
            VerifyResetCodeCommand verifyResetCodeCommand,
            ResetPasswordCommand resetPasswordCommand) {
        this.registerCommand = registerCommand;
        this.loginCommand = loginCommand;
        this.refreshCommand = refreshCommand;
        this.logoutCommand = logoutCommand;
        this.forgotPasswordCommand = forgotPasswordCommand;
        this.verifyResetCodeCommand = verifyResetCodeCommand;
        this.resetPasswordCommand = resetPasswordCommand;
    }

    @PostMapping(ApiRoutes.REGISTER)
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registerCommand.execute(request));
    }

    @PostMapping(ApiRoutes.LOGIN)
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(loginCommand.execute(request));
    }

    @PostMapping(ApiRoutes.REFRESH)
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(refreshCommand.execute(request));
    }

    @PostMapping(ApiRoutes.LOGOUT)
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        logoutCommand.execute(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(ApiRoutes.FORGOT_PASSWORD)
    public ResponseEntity<ResetChallengeResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(forgotPasswordCommand.execute(request));
    }

    @PostMapping(ApiRoutes.VERIFY_RESET_CODE)
    public ResponseEntity<Void> verifyResetCode(@Valid @RequestBody VerifyResetCodeRequest request) {
        verifyResetCodeCommand.execute(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping(ApiRoutes.RESET_PASSWORD)
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        resetPasswordCommand.execute(request);
        return ResponseEntity.ok().build();
    }
}
