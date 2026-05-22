package com.ticks.auth.controller;

import com.ticks.auth.entity.User;
import com.ticks.auth.service.MfaService;
import com.ticks.auth.service.MfaService.MfaStatus;
import com.ticks.auth.service.MfaService.VerificationResult;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth/mfa")
public class MfaController {

    private final MfaService mfaService;

    public MfaController(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @PostMapping("/send-code")
    public ResponseEntity<Map<String, String>> sendCode(@Valid @RequestBody SendCodeRequest request) {
        try {
            String challengeToken = mfaService.sendCode(UUID.fromString(request.userId()));
            return ResponseEntity.ok(Map.of("challengeToken", challengeToken));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<VerifyResponse> verify(@Valid @RequestBody VerifyRequest request) {
        VerificationResult result = mfaService.verifyCode(request.challengeToken(), request.code());

        if (result.isValid()) {
            return ResponseEntity.ok(new VerifyResponse(true, result.getUserId().toString(), null));
        }

        return ResponseEntity.badRequest().body(new VerifyResponse(false, null, result.getError()));
    }

    @GetMapping("/status")
    public ResponseEntity<MfaStatus> status(@AuthenticationPrincipal User user) {
        MfaStatus status = mfaService.getStatus(user.getId());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/enable")
    public ResponseEntity<MfaStatus> enable(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody EnableMfaRequest request
    ) {
        mfaService.enableMfa(user, request.email());
        MfaStatus status = mfaService.getStatus(user.getId());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/disable")
    public ResponseEntity<Void> disable(@AuthenticationPrincipal User user) {
        mfaService.disableMfa(user.getId());
        return ResponseEntity.noContent().build();
    }

    public record SendCodeRequest(@NotBlank String userId) {}
    public record VerifyRequest(@NotBlank String challengeToken, @NotBlank String code) {}
    public record VerifyResponse(boolean valid, String userId, String error) {}
    public record EnableMfaRequest(String email) {}
}
