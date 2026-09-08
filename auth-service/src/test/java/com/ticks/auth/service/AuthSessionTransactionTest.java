package com.ticks.auth.service;

import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.entity.PasswordResetTokenEntity;
import com.ticks.auth.entity.RefreshTokenEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.UserStatus;
import com.ticks.auth.exception.AccountLockedException;
import com.ticks.auth.repository.PasswordResetTokenRepository;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AuthSessionTransactionTest {

    @Autowired private AuthService authService;
    @Autowired private PasswordResetService passwordResetService;
    @Autowired private UserRepository userRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private PasswordResetTokenRepository resetTokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void nonexistentLoginReturnsBadCredentialsWithoutRollbackFailure() {
        String identifier = "missing-" + UUID.randomUUID() + "@example.test";
        assertThatThrownBy(() -> authService.login(new LoginRequest(identifier, "WrongPassword123!")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void failedLoginsPersistAndLockBothEmailAndUsername() {
        UserEntity user = createUser();
        try {
            for (int attempt = 1; attempt <= 5; attempt++) {
                String identifier = attempt % 2 == 0 ? user.getUsername() : user.getEmail();
                assertThatThrownBy(() -> authService.login(new LoginRequest(identifier, "WrongPassword123!")))
                        .isInstanceOf(BadCredentialsException.class);
                assertThat(userRepository.findById(user.getId()).orElseThrow().getFailedLoginAttempts())
                        .isEqualTo(attempt);
            }
            assertThatThrownBy(() -> authService.login(new LoginRequest(user.getEmail(), "OriginalPassword123!")))
                    .isInstanceOf(AccountLockedException.class);
            assertThatThrownBy(() -> authService.login(new LoginRequest(user.getUsername(), "OriginalPassword123!")))
                    .isInstanceOf(AccountLockedException.class);
        } finally {
            userRepository.deleteById(user.getId());
        }
    }

    @Test
    void passwordRecoveryRevokesEveryRefreshSession() {
        UserEntity user = createUser();
        user.lockAccount(java.time.Duration.ofMinutes(15));
        userRepository.save(user);
        List<RefreshTokenEntity> sessions = refreshTokenRepository.saveAll(List.of(
                new RefreshTokenEntity(user.getId(), UUID.randomUUID().toString(), LocalDateTime.now().plusDays(1)),
                new RefreshTokenEntity(user.getId(), UUID.randomUUID().toString(), LocalDateTime.now().plusDays(1))
        ));
        PasswordResetTokenEntity challenge = new PasswordResetTokenEntity(
                user.getId(), UUID.randomUUID().toString(), LocalDateTime.now().plusMinutes(10));
        challenge.setCodeHash(passwordEncoder.encode("123456"));
        challenge.markVerified();
        resetTokenRepository.save(challenge);
        try {
            passwordResetService.resetPassword(challenge.getToken(), "UpdatedPassword123!");

            assertThat(refreshTokenRepository.findByUserId(user.getId()))
                    .hasSize(2).allMatch(RefreshTokenEntity::isRevoked);
            assertThat(passwordEncoder.matches("UpdatedPassword123!",
                    userRepository.findById(user.getId()).orElseThrow().getPasswordHash())).isTrue();
            assertThat(userRepository.findById(user.getId()).orElseThrow().isAccountLocked()).isFalse();
        } finally {
            resetTokenRepository.deleteById(challenge.getId());
            refreshTokenRepository.deleteAll(sessions);
            userRepository.deleteById(user.getId());
        }
    }

    private UserEntity createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UserEntity user = new UserEntity(null, "session-" + suffix + "@example.test", "session_" + suffix,
                passwordEncoder.encode("OriginalPassword123!"), "Session Test", null, UserStatus.OFFLINE);
        user.markEmailVerified();
        return userRepository.save(user);
    }
}
