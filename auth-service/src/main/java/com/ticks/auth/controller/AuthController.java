package com.ticks.auth.controller;

import com.ticks.auth.command.CommandBus;
import com.ticks.auth.command.ForgotPasswordCommand;
import com.ticks.auth.command.LoginCommand;
import com.ticks.auth.command.LogoutCommand;
import com.ticks.auth.command.RefreshCommand;
import com.ticks.auth.command.RegisterCommand;
import com.ticks.auth.command.ResetPasswordCommand;
import com.ticks.auth.command.VerifyResetCodeCommand;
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

    private final CommandBus commandBus;

    public AuthController(CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    @PostMapping(ApiRoutes.REGISTER)
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commandBus.send(new RegisterCommand(request)));
    }

    @PostMapping(ApiRoutes.LOGIN)
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(commandBus.send(new LoginCommand(request)));
    }

    @PostMapping(ApiRoutes.REFRESH)
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(commandBus.send(new RefreshCommand(request.refreshToken())));
    }

    @PostMapping(ApiRoutes.LOGOUT)
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        commandBus.send(new LogoutCommand(request.refreshToken()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(ApiRoutes.FORGOT_PASSWORD)
    public ResponseEntity<ResetChallengeResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(commandBus.send(new ForgotPasswordCommand(request)));
    }

    @PostMapping(ApiRoutes.VERIFY_RESET_CODE)
    public ResponseEntity<Void> verifyResetCode(@Valid @RequestBody VerifyResetCodeRequest request) {
        commandBus.send(new VerifyResetCodeCommand(request));
        return ResponseEntity.ok().build();
    }

    @PostMapping(ApiRoutes.RESET_PASSWORD)
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        commandBus.send(new ResetPasswordCommand(request));
        return ResponseEntity.ok().build();
    }
}
