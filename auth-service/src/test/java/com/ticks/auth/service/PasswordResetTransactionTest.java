package com.ticks.auth.service;

import com.ticks.auth.entity.PasswordResetTokenEntity;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.PasswordResetTokenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class PasswordResetTransactionTest {

    @Autowired private PasswordResetService service;
    @Autowired private PasswordResetTokenRepository repository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void invalidCodePersistsAttemptDespiteReturningAnError() {
        PasswordResetTokenEntity token = createToken(LocalDateTime.now().plusMinutes(10));
        try {
            assertThatThrownBy(() -> service.verifyCode(token.getToken(), "000000"))
                    .isInstanceOf(InvalidTokenException.class);

            assertThat(repository.findByToken(token.getToken())).get()
                    .extracting(PasswordResetTokenEntity::getAttempts).isEqualTo(1);
        } finally {
            repository.deleteAllById(java.util.List.of(token.getId()));
        }
    }

    @Test
    void expiredCodeIsRemovedDespiteReturningAnError() {
        PasswordResetTokenEntity token = createToken(LocalDateTime.now().minusMinutes(1));
        try {
            assertThatThrownBy(() -> service.verifyCode(token.getToken(), "123456"))
                    .isInstanceOf(InvalidTokenException.class);

            assertThat(repository.findByToken(token.getToken())).isEmpty();
        } finally {
            repository.deleteAllById(java.util.List.of(token.getId()));
        }
    }

    private PasswordResetTokenEntity createToken(LocalDateTime expiresAt) {
        PasswordResetTokenEntity token = new PasswordResetTokenEntity(
                UUID.randomUUID(), UUID.randomUUID().toString(), expiresAt);
        token.setCodeHash(passwordEncoder.encode("123456"));
        return repository.save(token);
    }
}
