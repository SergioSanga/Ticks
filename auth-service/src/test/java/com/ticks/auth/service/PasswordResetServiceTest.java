package com.ticks.auth.service;

import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.impl.PasswordResetServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private PasswordResetService service;

    private UserEntity user;
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "test@example.com";

    @BeforeEach
    void setUp() {
        service = new PasswordResetServiceImpl(
                userRepository, emailService, passwordEncoder, 6, 10, 3);
        user = new UserEntity(USER_ID, EMAIL, "testuser", "hash", "Test", null, UserEntity.UserStatus.OFFLINE);
    }

    @Test
    void createChallenge_shouldReturnChallengeToken_whenUserExists() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.of(user));

        ResetChallengeResponse response = service.createChallenge(EMAIL);

        assertThat(response.challengeToken()).isNotBlank();
        verify(emailService).sendPasswordResetEmail(eq(EMAIL), anyString());
    }

    @Test
    void createChallenge_shouldReturnNull_whenUserDoesNotExist() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.empty());

        ResetChallengeResponse response = service.createChallenge(EMAIL);

        assertThat(response.challengeToken()).isNull();
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
    }

    @Test
    void createChallenge_shouldReturnNull_whenUserIsDeleted() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.empty());

        ResetChallengeResponse response = service.createChallenge(EMAIL);

        assertThat(response.challengeToken()).isNull();
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
    }

    @Test
    void verifyCode_shouldSucceed_whenCodeIsValid() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);

        service.verifyCode(challenge.challengeToken(), extractCode());

        assertThat(challenge.challengeToken()).isNotNull();
    }

    @Test
    void verifyCode_shouldThrow_whenChallengeNotFound() {
        assertThatThrownBy(() -> service.verifyCode("unknown-token", "123456"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.not_found");
    }

    @Test
    void verifyCode_shouldThrow_whenCodeIsInvalid() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);

        assertThatThrownBy(() -> service.verifyCode(challenge.challengeToken(), "000000"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.invalid_code");
    }

    @Test
    void verifyCode_shouldThrow_whenMaxAttemptsExceeded() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String token = challenge.challengeToken();

        assertThatThrownBy(() -> service.verifyCode(token, "000001")).isInstanceOf(InvalidTokenException.class);
        assertThatThrownBy(() -> service.verifyCode(token, "000002")).isInstanceOf(InvalidTokenException.class);
        assertThatThrownBy(() -> service.verifyCode(token, "000003")).isInstanceOf(InvalidTokenException.class);
        assertThatThrownBy(() -> service.verifyCode(token, "000004"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.max_attempts");
    }

    @Test
    void resetPassword_shouldUpdatePassword_whenChallengeIsValid() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        String newPassword = "newSecurePass123";
        service.verifyCode(challenge.challengeToken(), extractCode());

        service.resetPassword(challenge.challengeToken(), newPassword);

        assertThat(passwordEncoder.matches(newPassword, user.getPasswordHash())).isTrue();
        verify(userRepository).save(user);
    }

    @Test
    void resetPassword_shouldThrow_whenChallengeNotFound() {
        assertThatThrownBy(() -> service.resetPassword("unknown-token", "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.not_found");
    }

    @Test
    void resetPassword_shouldThrow_whenCodeNotVerified() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL)).thenReturn(Optional.of(user));
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);

        assertThatThrownBy(() -> service.resetPassword(challenge.challengeToken(), "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.reset.not_verified");
    }

    @Test
    void resetPassword_shouldThrow_whenUserIsDeleted() {
        when(userRepository.findByEmailAndDeletedFalse(EMAIL))
                .thenReturn(Optional.of(user))
                .thenReturn(Optional.empty());
        ResetChallengeResponse challenge = service.createChallenge(EMAIL);
        service.verifyCode(challenge.challengeToken(), extractCode());

        assertThatThrownBy(() -> service.resetPassword(challenge.challengeToken(), "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.user.not_found");
    }

    private String extractCode() {
        var codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetEmail(eq(EMAIL), codeCaptor.capture());
        return codeCaptor.getValue();
    }
}
