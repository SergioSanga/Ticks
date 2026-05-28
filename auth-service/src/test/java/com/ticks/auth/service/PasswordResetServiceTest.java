package com.ticks.auth.service;

import com.ticks.auth.entity.PasswordResetToken;
import com.ticks.auth.entity.User;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.PasswordResetTokenRepository;
import com.ticks.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private EmailService emailService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private PasswordResetService service;

    @Captor private ArgumentCaptor<PasswordResetToken> tokenCaptor;

    private User user;
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "test@example.com";

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(
                userRepository, tokenRepository, emailService, passwordEncoder, 60
        );
        user = new User(USER_ID, EMAIL, "testuser", "hash", "Test", null,
                User.UserStatus.OFFLINE, LocalDateTime.now(), LocalDateTime.now());
    }

    @Test
    void requestReset_shouldSendEmail_whenUserExists() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        service.requestReset(EMAIL);

        verify(tokenRepository).save(tokenCaptor.capture());
        assertThat(tokenCaptor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(tokenCaptor.getValue().getToken()).isNotBlank();
        assertThat(tokenCaptor.getValue().getExpiresAt()).isAfter(LocalDateTime.now());
        assertThat(tokenCaptor.getValue().isUsed()).isFalse();
        verify(emailService).sendPasswordResetEmail(EMAIL, tokenCaptor.getValue().getToken());
    }

    @Test
    void requestReset_shouldNotSendEmail_whenUserDoesNotExist() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        service.requestReset(EMAIL);

        verify(tokenRepository, never()).save(any());
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
    }

    @Test
    void requestReset_shouldNotSendEmail_whenUserIsDeleted() {
        user.setDeleted(true);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        service.requestReset(EMAIL);

        verify(tokenRepository, never()).save(any());
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
    }

    @Test
    void resetPassword_shouldUpdatePassword_whenTokenIsValid() {
        String token = "validToken123";
        String newPassword = "newSecurePass123";
        PasswordResetToken resetToken = new PasswordResetToken(
                USER_ID, token, LocalDateTime.now().plusMinutes(30));
        resetToken.setId(UUID.randomUUID());
        when(tokenRepository.findByToken(token)).thenReturn(Optional.of(resetToken));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        service.resetPassword(token, newPassword);

        assertThat(passwordEncoder.matches(newPassword, user.getPasswordHash())).isTrue();
        assertThat(resetToken.isUsed()).isTrue();
        verify(userRepository).save(user);
        verify(tokenRepository).save(resetToken);
    }

    @Test
    void resetPassword_shouldThrow_whenTokenNotFound() {
        when(tokenRepository.findByToken("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword("unknown", "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("Invalid or expired");
    }

    @Test
    void resetPassword_shouldThrow_whenTokenIsUsed() {
        String token = "usedToken";
        PasswordResetToken resetToken = new PasswordResetToken(USER_ID, token, LocalDateTime.now().plusMinutes(30));
        resetToken.setUsed(true);
        when(tokenRepository.findByToken(token)).thenReturn(Optional.of(resetToken));

        assertThatThrownBy(() -> service.resetPassword(token, "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("already been used");
    }

    @Test
    void resetPassword_shouldThrow_whenTokenIsExpired() {
        String token = "expiredToken";
        PasswordResetToken resetToken = new PasswordResetToken(
                USER_ID, token, LocalDateTime.now().minusMinutes(1));
        when(tokenRepository.findByToken(token)).thenReturn(Optional.of(resetToken));

        assertThatThrownBy(() -> service.resetPassword(token, "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void resetPassword_shouldThrow_whenUserIsDeleted() {
        String token = "deletedUserToken";
        user.setDeleted(true);
        PasswordResetToken resetToken = new PasswordResetToken(
                USER_ID, token, LocalDateTime.now().plusMinutes(30));
        resetToken.setId(UUID.randomUUID());
        when(tokenRepository.findByToken(token)).thenReturn(Optional.of(resetToken));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.resetPassword(token, "pass1234"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("no longer active");
    }
}
