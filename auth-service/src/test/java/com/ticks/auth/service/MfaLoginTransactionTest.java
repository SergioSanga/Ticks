package com.ticks.auth.service;

import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.UserStatus;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.mockito.ArgumentCaptor;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Callable;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class MfaLoginTransactionTest {
    @Autowired private AuthService authService;
    @Autowired private MfaService mfaService;
    @Autowired private UserRepository users;
    @Autowired private RefreshTokenRepository sessions;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtService jwt;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;
    @MockBean private EmailService emailService;

    private UserEntity createUser() {
        String suffix = UUID.randomUUID().toString();
        UserEntity user = new UserEntity(null, suffix + "@example.test", suffix,
                encoder.encode("OriginalPassword123!"), "MFA Test", null, UserStatus.OFFLINE);
        user.markEmailVerified();
        user = users.save(user);
        mfaService.enableMfa(user.getId(), user.getEmail(), null);
        return user;
    }

    private String sentCode(UserEntity user) {
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendMfaCode(eq(user.getEmail()), code.capture());
        return code.getValue();
    }

    @Test
    void passwordLoginDoesNotIssueTokensBeforeMfaAndCodeIsSingleUse() {
        UserEntity user = createUser();
        AuthResponse pending = authService.login(new LoginRequest(user.getEmail(), "OriginalPassword123!"));
        assertThat(pending.accessToken()).isNull();
        assertThat(pending.refreshToken()).isNull();
        assertThat(sessions.findByUserId(user.getId())).isEmpty();
        String code = sentCode(user);
        AuthResponse authenticated = authService.completeMfa(pending.mfaChallengeToken(), code);
        assertThat(authenticated.userId()).isEqualTo(user.getId());
        assertThat(authenticated.accessToken()).isNotBlank();
        assertThatThrownBy(() -> authService.completeMfa(pending.mfaChallengeToken(), code))
                .isInstanceOf(InvalidTokenException.class);
        assertThat(sessions.findByUserId(user.getId())).hasSize(1);
    }

    @Test
    void failedAttemptsSurviveTheAuthenticationException() {
        UserEntity user = createUser();
        AuthResponse pending = authService.login(new LoginRequest(user.getEmail(), "OriginalPassword123!"));
        String code = sentCode(user);
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int attempt = 0; attempt < 3; attempt++) {
            assertThatThrownBy(() -> authService.completeMfa(pending.mfaChallengeToken(), wrong))
                    .isInstanceOf(InvalidTokenException.class);
        }
        assertThatThrownBy(() -> authService.completeMfa(pending.mfaChallengeToken(), code))
                .isInstanceOf(InvalidTokenException.class);
        assertThat(sessions.findByUserId(user.getId())).isEmpty();
    }

    @Test
    void rejectsOtherTokenPurposesAndInvalidatedChallenges() {
        UserEntity user = createUser();
        assertThatThrownBy(() -> authService.completeMfa(jwt.generateAccessToken(user.getId()), "123456"))
                .isInstanceOf(InvalidTokenException.class);
        AuthResponse pending = authService.login(new LoginRequest(user.getEmail(), "OriginalPassword123!"));
        String code = sentCode(user);
        mfaService.invalidateChallenges(user.getId());
        assertThatThrownBy(() -> authService.completeMfa(pending.mfaChallengeToken(), code))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void resendHonorsCooldownAndInvalidatesPreviousCode() {
        UserEntity user = createUser();
        AuthResponse pending = authService.login(new LoginRequest(user.getEmail(), "OriginalPassword123!"));
        String oldCode = sentCode(user);
        assertThatThrownBy(() -> authService.resendMfa(pending.mfaChallengeToken()))
                .isInstanceOf(com.ticks.auth.exception.MfaException.class);
        jdbc.update("update mfa_challenges set created_at = ? where user_id = ?",
                java.sql.Timestamp.valueOf(java.time.LocalDateTime.now().minusMinutes(2)), user.getId());
        AuthResponse resent = authService.resendMfa(pending.mfaChallengeToken());
        assertThat(resent.mfaChallengeToken()).isNotEqualTo(pending.mfaChallengeToken());
        assertThatThrownBy(() -> authService.completeMfa(pending.mfaChallengeToken(), oldCode))
                .isInstanceOf(InvalidTokenException.class);
        ArgumentCaptor<String> codes = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(2)).sendMfaCode(eq(user.getEmail()), codes.capture());
        authService.completeMfa(resent.mfaChallengeToken(), codes.getAllValues().get(1));
        assertThatThrownBy(() -> authService.resendMfa(resent.mfaChallengeToken()))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void concurrentRefreshRotatesOnlyOnce() throws Exception {
        UserEntity user = createUser();
        mfaService.disableMfa(user.getId());
        AuthResponse session = authService.login(new LoginRequest(user.getEmail(), "OriginalPassword123!"));
        Callable<Boolean> refresh = () -> {
            try {
                authService.refresh(session.refreshToken());
                return true;
            } catch (InvalidTokenException expected) { return false; }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = executor.invokeAll(List.of(refresh, refresh));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(sessions.findByUserIdAndRevokedFalse(user.getId())).hasSize(1);
    }

    @Test
    void concurrentCodeSubmissionsCreateOnlyOneSession() throws Exception {
        UserEntity user = createUser();
        AuthResponse pending = authService.login(new LoginRequest(user.getEmail(), "OriginalPassword123!"));
        String code = sentCode(user);
        Callable<Boolean> complete = () -> {
            try {
                authService.completeMfa(pending.mfaChallengeToken(), code);
                return true;
            } catch (InvalidTokenException expected) { return false; }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = executor.invokeAll(List.of(complete, complete));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(sessions.findByUserId(user.getId())).hasSize(1);
    }
}
