package com.ticks.auth.controller;

import com.ticks.auth.dto.request.MfaEnableRequest;
import com.ticks.auth.dto.request.MfaSendCodeRequest;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.service.MfaService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/auth/mfa")
public class MfaController {

    private final MfaService mfaService;

    public MfaController(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @PostMapping("/send-code")
    public ResponseEntity<MfaSendCodeResponse> sendCode(@Valid @RequestBody MfaSendCodeRequest request) {
        MfaSendCodeResponse response = mfaService.sendCode(UUID.fromString(request.userId()));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<MfaVerifyResponse> verify(@Valid @RequestBody MfaVerifyRequest request) {
        MfaVerifyResponse response = mfaService.verifyCode(request.challengeToken(), request.code());

        if (response.valid()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @GetMapping("/status")
    public ResponseEntity<MfaStatusResponse> status(@AuthenticationPrincipal User user) {
        MfaStatusResponse status = mfaService.getStatus(user.getId());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/enable")
    public ResponseEntity<MfaStatusResponse> enable(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody MfaEnableRequest request
    ) {
        MfaStatusResponse status = mfaService.enableMfa(user, request.email());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/disable")
    public ResponseEntity<Void> disable(@AuthenticationPrincipal User user) {
        mfaService.disableMfa(user.getId());
        return ResponseEntity.noContent().build();
    }
}
