package com.ticks.auth.command.mfa;

import com.ticks.auth.command.AbstractCommand;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Service;

@Service
public final class VerifyMfaCommand extends AbstractCommand<MfaVerifyRequest, MfaVerifyResponse> {

    private final MfaService mfaService;

    public VerifyMfaCommand(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    protected MfaVerifyResponse onExecute(MfaVerifyRequest request) {
        return mfaService.verifyCode(request.challengeToken(), request.code());
    }
}
