package com.ticks.auth.controller;

import com.ticks.auth.command.CommandInvoker;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.command.DisableMfaCommand;
import com.ticks.auth.command.EnableMfaCommand;
import com.ticks.auth.command.GetMfaStatusCommand;
import com.ticks.auth.command.SendMfaCodeCommand;
import com.ticks.auth.command.VerifyMfaCommand;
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
@RequestMapping(ApiRoutes.MFA)
public class MfaController {

    private final CommandInvoker commandInvoker;
    private final MfaService mfaService;

    public MfaController(CommandInvoker commandInvoker, MfaService mfaService) {
        this.commandInvoker = commandInvoker;
        this.mfaService = mfaService;
    }

    @PostMapping(ApiRoutes.SEND_CODE)
    public ResponseEntity<MfaSendCodeResponse> sendCode(@Valid @RequestBody MfaSendCodeRequest request) {
        MfaSendCodeResponse response = commandInvoker.execute(
                new SendMfaCodeCommand(mfaService, UUID.fromString(request.userId())),
                "Send MFA code");
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.VERIFY)
    public ResponseEntity<MfaVerifyResponse> verify(@Valid @RequestBody MfaVerifyRequest request) {
        MfaVerifyResponse response = commandInvoker.execute(
                new VerifyMfaCommand(mfaService, request.challengeToken(), request.code()),
                "Verify MFA code");

        if (response.valid()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @GetMapping(ApiRoutes.STATUS)
    public ResponseEntity<MfaStatusResponse> status(@AuthenticationPrincipal User user) {
        MfaStatusResponse status = commandInvoker.execute(
                new GetMfaStatusCommand(mfaService, user.getId()),
                "Get MFA status");
        return ResponseEntity.ok(status);
    }

    @PostMapping(ApiRoutes.ENABLE)
    public ResponseEntity<MfaStatusResponse> enable(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody MfaEnableRequest request
    ) {
        MfaStatusResponse status = commandInvoker.execute(
                new EnableMfaCommand(mfaService, user, request.email()),
                "Enable MFA");
        return ResponseEntity.ok(status);
    }

    @PostMapping(ApiRoutes.DISABLE)
    public ResponseEntity<Void> disable(@AuthenticationPrincipal User user) {
        commandInvoker.execute(
                new DisableMfaCommand(mfaService, user.getId()),
                "Disable MFA");
        return ResponseEntity.noContent().build();
    }
}
