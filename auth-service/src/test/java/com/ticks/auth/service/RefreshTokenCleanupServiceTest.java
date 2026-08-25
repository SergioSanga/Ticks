package com.ticks.auth.service;

import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.service.impl.RefreshTokenCleanupService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenCleanupServiceTest {

    @Mock private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenCleanupService service;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenCleanupService(refreshTokenRepository);
    }

    @Test
    void cleanupExpiredTokens_shouldUseCurrentTimeAsCutoff() {
        when(refreshTokenRepository.deleteByExpiresAtBefore(any(LocalDateTime.class)))
                .thenReturn(10L);

        service.cleanupExpiredTokens();

        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(refreshTokenRepository).deleteByExpiresAtBefore(captor.capture());
        assertThat(captor.getValue()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void cleanupExpiredTokens_shouldNotInteractFurther() {
        when(refreshTokenRepository.deleteByExpiresAtBefore(any(LocalDateTime.class)))
                .thenReturn(0L);

        service.cleanupExpiredTokens();

        verify(refreshTokenRepository).deleteByExpiresAtBefore(any(LocalDateTime.class));
        verifyNoMoreInteractions(refreshTokenRepository);
    }
}
