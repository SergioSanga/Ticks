package com.ticks.auth.command.mfa;

import com.ticks.auth.command.AbstractCommand;
import com.ticks.auth.dto.request.MfaSendCodeRequest;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public final class SendMfaCodeCommand extends AbstractCommand<MfaSendCodeRequest, MfaSendCodeResponse> {

    private final MfaService mfaService;

    public SendMfaCodeCommand(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    protected MfaSendCodeResponse onExecute(MfaSendCodeRequest request) {
        return mfaService.sendCode(UUID.fromString(request.userId()));
    }
}
