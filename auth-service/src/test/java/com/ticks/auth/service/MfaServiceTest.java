package com.ticks.auth.service;

import com.ticks.auth.config.MfaProperties;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.entity.MfaChallengeEntity;
import com.ticks.auth.entity.MfaSettingEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.UserStatus;
import com.ticks.auth.exception.MfaException;
import com.ticks.auth.exception.NotFoundException;
import com.ticks.auth.mapper.MfaMapper;
import com.ticks.auth.repository.MfaChallengeRepository;
import com.ticks.auth.repository.MfaSettingRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.impl.MfaServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MfaServiceTest {

    @Mock private MfaSettingRepository mfaSettingRepository;
    @Mock private MfaChallengeRepository mfaChallengeRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;
    @Mock private MfaMapper mapper;
    @Mock private PlatformTransactionManager transactionManager;

    private static final int CODE_LENGTH = 6;
    private static final int CODE_EXPIRATION_MINUTES = 5;
    private static final int MAX_ATTEMPTS_PER_CHALLENGE = 3;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private MfaService mfaService;

    private UUID userId;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        mfaService = new MfaServiceImpl(
                mfaSettingRepository, mfaChallengeRepository, userRepository,
                emailService, mapper, passwordEncoder,
                new MfaProperties(CODE_LENGTH, CODE_EXPIRATION_MINUTES, MAX_ATTEMPTS_PER_CHALLENGE, RESEND_COOLDOWN_SECONDS),
                transactionManager
        );
        userId = UUID.randomUUID();
        user = new UserEntity(userId, "test@example.com", "testuser", "hash", "Test", null, UserStatus.ONLINE);
        lenient().when(mfaChallengeRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void sendCodeSucceeds() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "test@example.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));
        when(mfaChallengeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.empty());
        when(mfaChallengeRepository.findByUserIdAndVerifiedFalse(userId)).thenReturn(List.of());

        MfaSendCodeResponse response = mfaService.sendCode(userId);

        assertThat(response).isNotNull();
        assertThat(response.challengeToken()).isNotBlank();
        verify(emailService).sendMfaCode(eq("test@example.com"), anyString());
        verify(mfaChallengeRepository).save(any());
    }

    @Test
    void sendCodeThrowsWhenMfaDisabled() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(MfaException.class, () -> mfaService.sendCode(userId));
        verify(emailService, never()).sendMfaCode(anyString(), anyString());
    }

    @Test
    void sendCode_shouldThrow_whenChallengeSentRecently() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "test@example.com");

        MfaChallengeEntity recent = new MfaChallengeEntity(
                userId, "token", LocalDateTime.now().plusMinutes(5));
        ReflectionTestUtils.setField(recent, "createdAt", LocalDateTime.now());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));
        when(mfaChallengeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.of(recent));

        MfaException ex = assertThrows(MfaException.class, () -> mfaService.sendCode(userId));

        assertThat(ex.getCode()).isEqualTo("error.mfa.resend_cooldown");
        verify(emailService, never()).sendMfaCode(anyString(), anyString());
        verify(mfaChallengeRepository, never()).save(any());
    }

    @Test
    void sendCode_shouldProceed_whenLastChallengeIsOlderThanCooldown() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "test@example.com");

        MfaChallengeEntity old = new MfaChallengeEntity(
                userId, "token", LocalDateTime.now().plusMinutes(5));
        ReflectionTestUtils.setField(old, "createdAt", LocalDateTime.now().minusMinutes(2));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));
        when(mfaChallengeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.of(old));
        when(mfaChallengeRepository.findByUserIdAndVerifiedFalse(userId)).thenReturn(List.of());

        MfaSendCodeResponse response = mfaService.sendCode(userId);

        assertThat(response).isNotNull();
        verify(emailService).sendMfaCode(eq("test@example.com"), anyString());
    }

    @Test
    void sendCode_shouldProceed_whenNoPreviousChallenge() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "test@example.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));
        when(mfaChallengeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.empty());
        when(mfaChallengeRepository.findByUserIdAndVerifiedFalse(userId)).thenReturn(List.of());

        MfaSendCodeResponse response = mfaService.sendCode(userId);

        assertThat(response).isNotNull();
        verify(emailService).sendMfaCode(eq("test@example.com"), anyString());
    }

    @Test
    void verifyCodeFailsWithInvalidToken() {
        when(mfaChallengeRepository.findByChallengeToken("nonexistent")).thenReturn(Optional.empty());

        MfaVerifyResponse response = mfaService.verifyCode("nonexistent", "123456");

        assertFalse(response.valid());
        assertThat(response.error()).isEqualTo("error.mfa.no_challenge");
    }

    @Test
    void verifyCodeFailsWithWrongCode() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "test@example.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));
        when(mfaChallengeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.empty());
        when(mfaChallengeRepository.findByUserIdAndVerifiedFalse(userId)).thenReturn(List.of());

        MfaSendCodeResponse sendResponse = mfaService.sendCode(userId);

        String sentCode = extractSentCode();
        MfaChallengeEntity entity = new MfaChallengeEntity(
                userId, sendResponse.challengeToken(), LocalDateTime.now().plusMinutes(5));
        entity.setCodeHash(passwordEncoder.encode(sentCode));
        when(mfaChallengeRepository.findByChallengeToken(sendResponse.challengeToken()))
                .thenReturn(Optional.of(entity));

        MfaVerifyResponse response = mfaService.verifyCode(sendResponse.challengeToken(), "000000");

        assertFalse(response.valid());
        assertThat(response.error()).isEqualTo("error.mfa.invalid_code");
    }

    @Test
    void verifyCodeExceedsMaxAttempts() {
        String token = "test-token";
        MfaChallengeEntity entity = new MfaChallengeEntity(
                userId, token, LocalDateTime.now().plusMinutes(5));
        entity.setCodeHash(passwordEncoder.encode("123456"));

        when(mfaChallengeRepository.findByChallengeToken(token)).thenReturn(Optional.of(entity));

        mfaService.verifyCode(token, "000000");
        mfaService.verifyCode(token, "000000");
        mfaService.verifyCode(token, "000000");

        MfaVerifyResponse exceeded = mfaService.verifyCode(token, "000000");
        assertFalse(exceeded.valid());
        assertThat(exceeded.error()).isEqualTo("error.mfa.max_attempts");

        MfaVerifyResponse gone = mfaService.verifyCode(token, "000000");
        assertFalse(gone.valid());
        assertThat(gone.error()).isEqualTo("error.mfa.no_challenge");
    }

    @Test
    void enableMfaSucceeds() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        MfaStatusResponse expectedResponse = new MfaStatusResponse(true, "EMAIL", "test@example.com");

        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.save(any(MfaSettingEntity.class))).thenReturn(setting);
        when(mapper.toStatusResponse(any(MfaSettingEntity.class))).thenReturn(expectedResponse);

        MfaStatusResponse response = mfaService.enableMfa(userId, "test@example.com");

        assertNotNull(response);
        assertTrue(response.enabled());
        assertEquals("EMAIL", response.method());
    }

    @Test
    void sendCode_goesToRegisteredEmail_evenIfSettingHasAnotherAddress() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "old-override@example.org");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));
        when(mfaChallengeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.empty());
        when(mfaChallengeRepository.findByUserIdAndVerifiedFalse(userId)).thenReturn(List.of());

        mfaService.sendCode(userId);

        verify(emailService).sendMfaCode(eq("test@example.com"), anyString());
    }

    @Test
    void disableMfaSucceeds() {
        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "test@example.com");

        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));

        mfaService.disableMfa(userId);

        assertFalse(setting.isEnabled());
        verify(mfaSettingRepository).save(setting);
    }

    @Test
    void getStatusReturnsDisabledWhenNoSetting() {
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.empty());

        MfaStatusResponse expected = new MfaStatusResponse(false, null, null);
        when(mapper.disabledResponse()).thenReturn(expected);

        MfaStatusResponse response = mfaService.getStatus(userId);

        assertNotNull(response);
        assertFalse(response.enabled());
    }

    @Test
    void verifyCode_shouldReturnExpired_whenCodeExpired() {
        MfaService expiredService = new MfaServiceImpl(
                mfaSettingRepository, mfaChallengeRepository, userRepository,
                emailService, mapper, passwordEncoder,
                new MfaProperties(CODE_LENGTH, 0, MAX_ATTEMPTS_PER_CHALLENGE, RESEND_COOLDOWN_SECONDS),
                transactionManager
        );

        MfaSettingEntity setting = new MfaSettingEntity(user);
        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, "test@example.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.of(setting));
        when(mfaChallengeRepository.findByUserIdAndVerifiedFalse(userId)).thenReturn(List.of());

        MfaSendCodeResponse sendResponse = expiredService.sendCode(userId);
        String sentCode = extractSentCode();

        MfaChallengeEntity entity = new MfaChallengeEntity(
                userId, sendResponse.challengeToken(), LocalDateTime.now().minusMinutes(1));
        entity.setCodeHash(passwordEncoder.encode(sentCode));
        when(mfaChallengeRepository.findByChallengeToken(sendResponse.challengeToken()))
                .thenReturn(Optional.of(entity));

        MfaVerifyResponse response = expiredService.verifyCode(sendResponse.challengeToken(), "000000");

        assertFalse(response.valid());
        assertEquals("error.mfa.code_expired", response.error());
    }

    @Test
    void sendCode_shouldThrow_whenUserNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> mfaService.sendCode(userId));
        verify(emailService, never()).sendMfaCode(anyString(), anyString());
    }

    @Test
    void enableMfa_shouldThrow_whenUserNotFound() {
        when(mfaSettingRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> mfaService.enableMfa(userId, "test@example.com"));
    }

    private String extractSentCode() {
        var codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendMfaCode(eq("test@example.com"), codeCaptor.capture());
        return codeCaptor.getValue();
    }
}
