package com.ticks.auth.controller;

import com.ticks.auth.command.CommandInvoker;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.command.ForgotPasswordCommand;
import com.ticks.auth.command.LoginCommand;
import com.ticks.auth.command.LogoutCommand;
import com.ticks.auth.command.RefreshCommand;
import com.ticks.auth.command.RegisterCommand;
import com.ticks.auth.command.ResetPasswordCommand;
import com.ticks.auth.command.VerifyResetCodeCommand;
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
import com.ticks.auth.service.AuthService;
import com.ticks.auth.service.PasswordResetService;
import com.ticks.auth.service.UserService;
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

    private final CommandInvoker commandInvoker;
    private final AuthService authService;
    private final UserService userService;
    private final PasswordResetService passwordResetService;

    public AuthController(
            CommandInvoker commandInvoker,
            AuthService authService,
            UserService userService,
            PasswordResetService passwordResetService
    ) {
        this.commandInvoker = commandInvoker;
        this.authService = authService;
        this.userService = userService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping(ApiRoutes.REGISTER)
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse response = commandInvoker.execute(
                new RegisterCommand(userService, request),
                "Register new user");
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(ApiRoutes.LOGIN)
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = commandInvoker.execute(
                new LoginCommand(authService, request),
                "User login");
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.REFRESH)
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = commandInvoker.execute(
                new RefreshCommand(authService, request.refreshToken()),
                "Token refresh");
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.LOGOUT)
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        commandInvoker.execute(
                new LogoutCommand(authService, request.refreshToken()),
                "User logout");
        return ResponseEntity.noContent().build();
    }

    @PostMapping(ApiRoutes.FORGOT_PASSWORD)
    public ResponseEntity<ResetChallengeResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        ResetChallengeResponse response = commandInvoker.execute(
                new ForgotPasswordCommand(passwordResetService, request),
                "Forgot password request");
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.VERIFY_RESET_CODE)
    public ResponseEntity<Void> verifyResetCode(@Valid @RequestBody VerifyResetCodeRequest request) {
        commandInvoker.execute(
                new VerifyResetCodeCommand(passwordResetService, request),
                "Verify reset code");
        return ResponseEntity.ok().build();
    }

    @PostMapping(ApiRoutes.RESET_PASSWORD)
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        commandInvoker.execute(
                new ResetPasswordCommand(passwordResetService, request),
                "Reset password");
        return ResponseEntity.ok().build();
    }
}
