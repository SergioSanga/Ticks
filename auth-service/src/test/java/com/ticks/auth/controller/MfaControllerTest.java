package com.ticks.auth.controller;

import com.ticks.auth.command.mfa.DisableMfaCommand;
import com.ticks.auth.command.mfa.EnableMfaCommand;
import com.ticks.auth.command.mfa.GetMfaStatusCommand;
import com.ticks.auth.command.mfa.SendMfaCodeCommand;
import com.ticks.auth.command.mfa.VerifyMfaCommand;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.dto.transfer.AuthenticatedUser;
import com.ticks.auth.exception.NotFoundException;
import com.ticks.auth.exception.GlobalExceptionHandler;
import com.ticks.auth.i18n.MessageManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MfaController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {MfaController.class, GlobalExceptionHandler.class, MessageManager.class})
class MfaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SendMfaCodeCommand sendMfaCodeCommand;

    @MockBean
    private VerifyMfaCommand verifyMfaCommand;

    @MockBean
    private GetMfaStatusCommand getMfaStatusCommand;

    @MockBean
    private EnableMfaCommand enableMfaCommand;

    @MockBean
    private DisableMfaCommand disableMfaCommand;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String CHALLENGE_TOKEN = "test-challenge-token";
    private static final String CODE = "123456";

    @BeforeEach
    void setUp() {
        AuthenticatedUser principal = new AuthenticatedUser(USER_ID, "test@test.com");
        var auth = new UsernamePasswordAuthenticationToken(principal, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sendCode_returnsOk() throws Exception {
        when(sendMfaCodeCommand.execute(any())).thenReturn(new MfaSendCodeResponse(CHALLENGE_TOKEN));

        mockMvc.perform(post("/auth/mfa/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + USER_ID + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeToken").value(CHALLENGE_TOKEN));
    }

    @Test
    void sendCode_mismatchedUserId_returnsForbidden() throws Exception {
        UUID otherUserId = UUID.randomUUID();

        mockMvc.perform(post("/auth/mfa/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + otherUserId + "\"}"))
                .andExpect(status().isForbidden());

        verify(sendMfaCodeCommand, never()).execute(any());
    }

    @Test
    void sendCode_missingUserId_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/auth/mfa/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void verifyCode_success_returnsOk() throws Exception {
        when(verifyMfaCommand.execute(any())).thenReturn(new MfaVerifyResponse(true, USER_ID.toString(), null));

        mockMvc.perform(post("/auth/mfa/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"" + CHALLENGE_TOKEN + "\",\"code\":\"" + CODE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()));
    }

    @Test
    void verifyCode_invalid_returnsUnauthorized() throws Exception {
        when(verifyMfaCommand.execute(any())).thenReturn(new MfaVerifyResponse(false, null, "error.mfa.invalid_code"));

        mockMvc.perform(post("/auth/mfa/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"" + CHALLENGE_TOKEN + "\",\"code\":\"000000\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value("Invalid verification code"));
    }

    @Test
    void verifyCode_missingFields_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/auth/mfa/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enableMfa_returnsOk() throws Exception {
        MfaStatusResponse response = new MfaStatusResponse(true, "EMAIL", "test@test.com");
        when(enableMfaCommand.execute(any())).thenReturn(response);

        mockMvc.perform(post("/auth/mfa/enable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@test.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.method").value("EMAIL"))
                .andExpect(jsonPath("$.email").value("test@test.com"));
    }

    @Test
    void disableMfa_returnsNoContent() throws Exception {
        mockMvc.perform(post("/auth/mfa/disable")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(disableMfaCommand).execute(USER_ID);
    }

    @Test
    void status_returnsOk() throws Exception {
        MfaStatusResponse response = new MfaStatusResponse(true, "EMAIL", "test@test.com");
        when(getMfaStatusCommand.execute(USER_ID)).thenReturn(response);

        mockMvc.perform(get("/auth/mfa/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.method").value("EMAIL"));
    }

    @Test
    void sendCode_userNotFound_returnsNotFound() throws Exception {
        when(sendMfaCodeCommand.execute(any())).thenThrow(new NotFoundException("error.user.not_found"));

        mockMvc.perform(post("/auth/mfa/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + USER_ID + "\"}"))
                .andExpect(status().isNotFound());
    }
}
