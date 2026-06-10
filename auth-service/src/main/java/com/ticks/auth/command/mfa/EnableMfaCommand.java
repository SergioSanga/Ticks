package com.ticks.auth.command.mfa;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.command.input.EnableMfaInput;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Service;

@Service
public final class EnableMfaCommand extends CommandExecutor<EnableMfaInput, MfaStatusResponse> {

    private final MfaService mfaService;

    public EnableMfaCommand(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    protected MfaStatusResponse onExecute(EnableMfaInput input) {
        return mfaService.enableMfa(input.userId(), input.userEmail(), input.emailOverride());
    }
}
