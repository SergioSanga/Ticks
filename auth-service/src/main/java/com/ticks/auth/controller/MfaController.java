package com.ticks.auth.controller;

import com.ticks.auth.command.input.EnableMfaInput;
import com.ticks.auth.command.mfa.DisableMfaCommand;
import com.ticks.auth.command.mfa.EnableMfaCommand;
import com.ticks.auth.command.mfa.GetMfaStatusCommand;
import com.ticks.auth.command.mfa.SendMfaCodeCommand;
import com.ticks.auth.command.mfa.VerifyMfaCommand;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.MfaEnableRequest;
import com.ticks.auth.dto.request.MfaSendCodeRequest;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.dto.transfer.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.MFA)
public class MfaController {

    private final SendMfaCodeCommand sendMfaCodeCommand;
    private final VerifyMfaCommand verifyMfaCommand;
    private final GetMfaStatusCommand getMfaStatusCommand;
    private final EnableMfaCommand enableMfaCommand;
    private final DisableMfaCommand disableMfaCommand;
    private final MessageSource messageSource;

    public MfaController(
            SendMfaCodeCommand sendMfaCodeCommand,
            VerifyMfaCommand verifyMfaCommand,
            GetMfaStatusCommand getMfaStatusCommand,
            EnableMfaCommand enableMfaCommand,
            DisableMfaCommand disableMfaCommand,
            MessageSource messageSource) {
        this.sendMfaCodeCommand = sendMfaCodeCommand;
        this.verifyMfaCommand = verifyMfaCommand;
        this.getMfaStatusCommand = getMfaStatusCommand;
        this.enableMfaCommand = enableMfaCommand;
        this.disableMfaCommand = disableMfaCommand;
        this.messageSource = messageSource;
    }

    @PostMapping(ApiRoutes.SEND_CODE)
    public ResponseEntity<MfaSendCodeResponse> sendCode(@Valid @RequestBody MfaSendCodeRequest request) {
        return ResponseEntity.ok(sendMfaCodeCommand.execute(request));
    }

    @PostMapping(ApiRoutes.VERIFY)
    public ResponseEntity<MfaVerifyResponse> verify(@Valid @RequestBody MfaVerifyRequest request) {
        MfaVerifyResponse response = verifyMfaCommand.execute(request);
        HttpStatus status = response.valid() ? HttpStatus.OK : HttpStatus.UNAUTHORIZED;
        String error = response.error() == null ? null
                : messageSource.getMessage(response.error(), null, response.error(), LocaleContextHolder.getLocale());
        return ResponseEntity.status(status).body(new MfaVerifyResponse(response.valid(), response.userId(), error));
    }

    @GetMapping(ApiRoutes.STATUS)
    public ResponseEntity<MfaStatusResponse> status(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(getMfaStatusCommand.execute(user.id()));
    }

    @PostMapping(ApiRoutes.ENABLE)
    public ResponseEntity<MfaStatusResponse> enable(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody MfaEnableRequest request) {
        return ResponseEntity.ok(enableMfaCommand.execute(new EnableMfaInput(user.id(), user.email(), request.email())));
    }

    @PostMapping(ApiRoutes.DISABLE)
    public ResponseEntity<Void> disable(@AuthenticationPrincipal AuthenticatedUser user) {
        disableMfaCommand.execute(user.id());
        return ResponseEntity.noContent().build();
    }
}
