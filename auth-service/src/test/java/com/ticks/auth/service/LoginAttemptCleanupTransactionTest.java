package com.ticks.auth.service;

import com.ticks.auth.entity.LoginAttemptEntity;
import com.ticks.auth.repository.LoginAttemptRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class LoginAttemptCleanupTransactionTest {
    @Autowired private LoginAttemptRepository repository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void deletesExpiredAttemptsWithoutACallerTransactionAndKeepsRecentAttempts() {
        var expired = repository.save(new LoginAttemptEntity("192.0.2.1", null));
        var recent = repository.save(new LoginAttemptEntity("192.0.2.2", null));
        try {
            jdbcTemplate.update("update login_attempts set created_at = ? where id = ?",
                    LocalDateTime.of(2000, 1, 1, 0, 0), expired.getId());
            int deleted = repository.deleteByCreatedAtBefore(LocalDateTime.of(2001, 1, 1, 0, 0));
            assertThat(deleted).isEqualTo(1);
            assertThat(repository.existsById(expired.getId())).isFalse();
            assertThat(repository.existsById(recent.getId())).isTrue();
        } finally {
            repository.deleteAllById(java.util.List.of(expired.getId(), recent.getId()));
        }
    }
}
