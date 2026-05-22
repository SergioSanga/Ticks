package com.ticks.auth.controller;

import com.ticks.auth.dto.MfaSendCodeRequest;
import com.ticks.auth.dto.MfaSendCodeResponse;
import com.ticks.auth.dto.MfaVerifyRequest;
import com.ticks.auth.dto.MfaVerifyResponse;
import com.ticks.auth.exception.GlobalExceptionHandler;
import com.ticks.auth.service.MfaService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MfaController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {MfaController.class, GlobalExceptionHandler.class})
class MfaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MfaService mfaService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String CHALLENGE_TOKEN = "test-challenge-token";
    private static final String CODE = "123456";

    @Test
    void sendCode_returnsOk() throws Exception {
        when(mfaService.sendCode(any(UUID.class)))
                .thenReturn(new MfaSendCodeResponse(CHALLENGE_TOKEN));

        mockMvc.perform(post("/auth/mfa/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"" + USER_ID + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeToken").value(CHALLENGE_TOKEN));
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
        when(mfaService.verifyCode(eq(CHALLENGE_TOKEN), eq(CODE)))
                .thenReturn(new MfaVerifyResponse(true, USER_ID.toString(), null));

        mockMvc.perform(post("/auth/mfa/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"" + CHALLENGE_TOKEN + "\",\"code\":\"" + CODE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()));
    }

    @Test
    void verifyCode_invalid_returnsUnauthorized() throws Exception {
        when(mfaService.verifyCode(eq(CHALLENGE_TOKEN), eq("000000")))
                .thenReturn(new MfaVerifyResponse(false, null, "Invalid verification code"));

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
}
