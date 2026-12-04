package com.ticks.auth.service;

import com.ticks.auth.config.PasswordResetProperties;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.entity.PasswordResetTokenEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.UserStatus;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.PasswordResetTokenRepository;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.impl.PasswordResetServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private static final int CODE_LENGTH = 6;
    private static final int CODE_EXPIRATION_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 3;

    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private EmailService emailService;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private MfaService mfaService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private PasswordResetService service;

    private UserEntity user;
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "test@example.com";

    @BeforeEach
    void setUp() {
        service = new PasswordResetServiceImpl(
                userRepository, tokenRepository, emailService, passwordEncoder,
                new PasswordResetProperties(CODE_LENGTH, CODE_EXPIRATION_MINUTES, MAX_ATTEMPTS),
                refreshTokenRepository, mfaService);
        user = new UserEntity(USER_ID, EMAIL, "testuser", "hash", "Test", null, UserStatus.OFFLINE);
        lenient().when(tokenRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void createChallenge_shouldReturnChallengeToken_whenUserExists() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        ResetChallengeResponse response = service.createChallenge(EMAIL);

        assertThat(response.challengeToken()).isNotBlank();
        verify(emailService).sendPasswordResetEmail(eq(EMAIL), anyString());
        verify(tokenRepository).save(any());
    }

    @Test
    void createChallenge_shouldReturnFakeToken_whenUserDoesNotExist() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        ResetChallengeResponse response = service.createChallenge(EMAIL);

        assertThat(response.challengeToken()).isNotBlank();
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void verifyCode_shouldSucceed_whenCodeIsValid() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);

        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        service.verifyCode(challenge.challengeToken(), capturedCode);

        assertThat(entity.isVerified()).isTrue();
        assertThat(challenge.challengeToken()).isNotNull();
    }

    @Test
    void verifyCode_shouldThrow_whenChallengeNotFound() {
        when(tokenRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.verifyCode("unknown-token", "123456"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.not_found");
    }

    @Test
    void verifyCode_shouldThrow_whenCodeIsInvalid() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.verifyCode(challenge.challengeToken(), "000000"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.invalid_code");
    }

    @Test
    void verifyCode_shouldThrow_whenMaxAttemptsExceeded() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            entity.incrementAttempts();
        }

        assertThatThrownBy(() -> service.verifyCode(challenge.challengeToken(), capturedCode))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.max_attempts");
    }

    @Test
    void resetPassword_shouldUpdatePassword_whenChallengeIsValid() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();
        String newPassword = "newSecurePass123";

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        entity.markVerified();
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        service.resetPassword(challenge.challengeToken(), newPassword);

        assertThat(passwordEncoder.matches(newPassword, user.getPasswordHash())).isTrue();
        verify(userRepository).save(user);
    }

    @Test
    void resetPassword_shouldThrow_whenChallengeNotFound() {
        when(tokenRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword("unknown-token", "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.not_found");
    }

    @Test
    void resetPassword_shouldThrow_whenCodeNotVerified() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.resetPassword(challenge.challengeToken(), "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.not_verified");
    }

    @Test
    void resetPassword_shouldThrow_whenUserIsDeleted() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        entity.markVerified();
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword(challenge.challengeToken(), "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.user.not_found");
    }

    @Test
    void verifyCode_shouldThrow_whenTokenAlreadyUsed() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        entity.markUsed();
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.verifyCode(challenge.challengeToken(), capturedCode))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.already_used");
    }

    @Test
    void verifyCode_shouldThrow_whenTokenExpired() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().minusMinutes(1));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.verifyCode(challenge.challengeToken(), capturedCode))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.code_expired");
    }

    @Test
    void resetPassword_shouldThrow_whenTokenAlreadyUsed() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        entity.markVerified();
        entity.markUsed();
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.resetPassword(challenge.challengeToken(), "newPass123"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.already_used");
    }

    @Test
    void resetPassword_shouldThrow_whenTokenExpired() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String capturedCode = extractCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                USER_ID, challenge.challengeToken(), LocalDateTime.now().minusMinutes(1));
        entity.setCodeHash(passwordEncoder.encode(capturedCode));
        entity.markVerified();
        when(tokenRepository.findByToken(challenge.challengeToken())).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.resetPassword(challenge.challengeToken(), "newPass123"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.code_expired");
    }

    @Test
    void createChallenge_shouldInvalidatePreviousTokens() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        PasswordResetTokenEntity oldToken = new PasswordResetTokenEntity(
                USER_ID, "old-token", LocalDateTime.now().plusMinutes(CODE_EXPIRATION_MINUTES));
        when(tokenRepository.findByUserIdAndUsedFalse(USER_ID)).thenReturn(List.of(oldToken));

        ResetChallengeResponse response = service.createChallenge(EMAIL);

        assertThat(oldToken.isUsed()).isTrue();
        assertThat(response.challengeToken()).isNotBlank();
        assertThat(response.challengeToken()).isNotEqualTo("old-token");
    }

    private String extractCode() {
        var codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetEmail(eq(EMAIL), codeCaptor.capture());
        return codeCaptor.getValue();
    }
}
