package com.ticks.auth.controller;

import com.ticks.auth.command.auth.ForgotPasswordCommand;
import com.ticks.auth.command.auth.GoogleLoginCommand;
import com.ticks.auth.command.auth.LoginCommand;
import com.ticks.auth.command.auth.LogoutCommand;
import com.ticks.auth.command.auth.RefreshCommand;
import com.ticks.auth.command.auth.RegisterCommand;
import com.ticks.auth.command.auth.ResendVerificationCommand;
import com.ticks.auth.command.auth.ResetPasswordCommand;
import com.ticks.auth.command.auth.VerifyEmailCommand;
import com.ticks.auth.command.auth.VerifyResetCodeCommand;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.exception.GlobalExceptionHandler;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.exception.VerificationRateLimitException;
import com.ticks.auth.i18n.MessageManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {AuthController.class, GlobalExceptionHandler.class, MessageManager.class})
class AuthControllerTest {
    @MockBean private com.ticks.auth.command.auth.ResendMfaLoginCommand resendMfaLoginCommand;
    @MockBean private com.ticks.auth.command.auth.CompleteMfaLoginCommand completeMfaLoginCommand;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RegisterCommand registerCommand;

    @MockBean
    private LoginCommand loginCommand;

    @MockBean
    private GoogleLoginCommand googleLoginCommand;

    @MockBean
    private RefreshCommand refreshCommand;

    @MockBean
    private LogoutCommand logoutCommand;

    @MockBean
    private ForgotPasswordCommand forgotPasswordCommand;

    @MockBean
    private VerifyResetCodeCommand verifyResetCodeCommand;

    @MockBean
    private ResetPasswordCommand resetPasswordCommand;

    @MockBean
    private VerifyEmailCommand verifyEmailCommand;

    @MockBean
    private ResendVerificationCommand resendVerificationCommand;

    @Test
    void login_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response = new AuthResponse(
                "access-token", "refresh-token", 900000L,
                userId, "user@test.com", "testuser", "Test User"
        );

        when(loginCommand.execute(any())).thenReturn(response);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@test.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.email").value("user@test.com"))
                .andExpect(jsonPath("$.userId").value(userId.toString()));
    }

    @Test
    void loginWithGoogle_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response = new AuthResponse(
                "access-token", "refresh-token", 900000L,
                userId, "user@example.test", "usergmail", "Google User"
        );

        when(googleLoginCommand.execute(any())).thenReturn(response);

        mockMvc.perform(post("/auth/oauth2/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"google-id-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.email").value("user@example.test"))
                .andExpect(jsonPath("$.userId").value(userId.toString()));
    }

    @Test
    void loginWithGoogle_missingToken_returns400() throws Exception {
        mockMvc.perform(post("/auth/oauth2/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        verify(googleLoginCommand, never()).execute(any());
    }

    @Test
    void login_invalidCredentials_returns401() throws Exception {
        when(loginCommand.execute(any())).thenThrow(new BadCredentialsException("Invalid email or password"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"wrong@test.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Authentication failed"));
    }

    @Test
    void login_blankEmail_returns400() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"password123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refresh_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response = new AuthResponse(
                "new-access", "new-refresh", 900000L,
                userId, "user@test.com", "testuser", "Test User"
        );

        when(refreshCommand.execute(any())).thenReturn(response);

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"valid-refresh-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh"));
    }

    @Test
    void refresh_invalidToken_returns401() throws Exception {
        when(refreshCommand.execute(any())).thenThrow(new InvalidTokenException("error.token.expired"));

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"expired-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid token"))
                .andExpect(jsonPath("$.message").value("Refresh token has expired"));
    }

    @Test
    void refresh_missingToken_returns400() throws Exception {
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_returns204() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"valid-refresh-token\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void logout_missingToken_returns400() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_returns201() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse response = new UserResponse(
                userId, "john_doe", "john@test.com", "John Doe",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );

        when(registerCommand.execute(any())).thenReturn(response);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"John Doe\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("john_doe"))
                .andExpect(jsonPath("$.email").value("john@test.com"));
    }

    @Test
    void register_duplicateUsername_returns409() throws Exception {
        when(registerCommand.execute(any())).thenThrow(new DuplicateResourceException("error.duplicate.username", "john_doe"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"John Doe\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Username already exists: john_doe"));
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        when(registerCommand.execute(any())).thenThrow(new DuplicateResourceException("error.duplicate.email", "john@test.com"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"jane_doe\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"Jane Doe\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Email already exists: john@test.com"));
    }

    @Test
    void register_invalidUsername_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bad user!\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"John\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_shortPassword_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\",\"email\":\"john@test.com\",\"password\":\"123\",\"name\":\"John\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_missingFields_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_usernameTooShort_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"John\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_nameTooShort_returns400() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"J\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void forgotPassword_returns200() throws Exception {
        when(forgotPasswordCommand.execute(any())).thenReturn(new ResetChallengeResponse("challenge-token-123"));

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@test.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeToken").value("challenge-token-123"));
    }

    @Test
    void forgotPassword_invalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void forgotPassword_emailNotFound_returns200WithNullToken() throws Exception {
        when(forgotPasswordCommand.execute(any())).thenReturn(new ResetChallengeResponse(null));

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"unknown@test.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeToken").doesNotExist());
    }

    @Test
    void verifyResetCode_returns200() throws Exception {
        mockMvc.perform(post("/auth/verify-reset-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"token-123\",\"code\":\"123456\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void verifyResetCode_missingFields_returns400() throws Exception {
        mockMvc.perform(post("/auth/verify-reset-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void verifyResetCode_invalidCode_returns401() throws Exception {
        when(verifyResetCodeCommand.execute(any())).thenThrow(new InvalidTokenException("error.reset.invalid_code"));

        mockMvc.perform(post("/auth/verify-reset-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"bad-token\",\"code\":\"000000\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void resetPassword_returns200() throws Exception {
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"challenge-token\",\"newPassword\":\"newPassword123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void resetPassword_shortPassword_returns400() throws Exception {
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"challenge-token\",\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetPassword_missingChallengeToken_returns400() throws Exception {
        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"newPassword123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetPassword_invalidChallenge_returns401() throws Exception {
        when(resetPasswordCommand.execute(any())).thenThrow(new InvalidTokenException("error.reset.not_found"));

        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"challengeToken\":\"bad-token\",\"newPassword\":\"newPassword123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void verifyEmail_returns200() throws Exception {
        mockMvc.perform(post("/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"valid-token\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void verifyEmail_missingToken_returns400() throws Exception {
        mockMvc.perform(post("/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resendVerification_returns200() throws Exception {
        mockMvc.perform(post("/auth/resend-verification")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@test.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void resendVerification_rateLimited_returns429() throws Exception {
        when(resendVerificationCommand.execute(any()))
                .thenThrow(new VerificationRateLimitException("error.email.verify_rate_limit"));

        mockMvc.perform(post("/auth/resend-verification")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@test.com\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void resendVerification_missingEmail_returns400() throws Exception {
        mockMvc.perform(post("/auth/resend-verification")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
