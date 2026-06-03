package com.ticks.auth.controller;

import com.ticks.auth.command.CommandBus;
import com.ticks.auth.command.DisableMfaCommand;
import com.ticks.auth.command.EnableMfaCommand;
import com.ticks.auth.command.GetMfaStatusCommand;
import com.ticks.auth.command.SendMfaCodeCommand;
import com.ticks.auth.command.VerifyMfaCommand;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.MfaEnableRequest;
import com.ticks.auth.dto.request.MfaSendCodeRequest;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.entity.User;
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

    private final CommandBus commandBus;

    public MfaController(CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    @PostMapping(ApiRoutes.SEND_CODE)
    public ResponseEntity<MfaSendCodeResponse> sendCode(@Valid @RequestBody MfaSendCodeRequest request) {
        return ResponseEntity.ok(commandBus.send(new SendMfaCodeCommand(UUID.fromString(request.userId()))));
    }

    @PostMapping(ApiRoutes.VERIFY)
    public ResponseEntity<MfaVerifyResponse> verify(@Valid @RequestBody MfaVerifyRequest request) {
        MfaVerifyResponse response = commandBus.send(new VerifyMfaCommand(request.challengeToken(), request.code()));
        HttpStatus status = response.valid() ? HttpStatus.OK : HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping(ApiRoutes.STATUS)
    public ResponseEntity<MfaStatusResponse> status(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(commandBus.send(new GetMfaStatusCommand(user.getId())));
    }

    @PostMapping(ApiRoutes.ENABLE)
    public ResponseEntity<MfaStatusResponse> enable(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody MfaEnableRequest request) {
        return ResponseEntity.ok(commandBus.send(new EnableMfaCommand(user, request.email())));
    }

    @PostMapping(ApiRoutes.DISABLE)
    public ResponseEntity<Void> disable(@AuthenticationPrincipal User user) {
        commandBus.send(new DisableMfaCommand(user.getId()));
        return ResponseEntity.noContent().build();
    }
}
