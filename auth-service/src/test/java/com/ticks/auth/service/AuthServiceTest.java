package com.ticks.auth.service;

import com.ticks.auth.config.JwtProperties;
import com.ticks.auth.config.LockoutProperties;
import com.ticks.auth.dto.request.GoogleAuthRequest;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.entity.RefreshTokenEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.UserStatus;
import com.ticks.auth.exception.AccountLockedException;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.mapper.UserMapper;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.security.GoogleTokenVerifier;
import com.ticks.auth.security.GoogleTokenVerifier.GoogleUserInfo;
import com.ticks.auth.security.JwtService;
import com.ticks.auth.service.impl.AuthServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    private JwtProperties jwtProperties;

    @Mock
    private UserMapper userMapper;

    @Mock
    private GoogleTokenVerifier googleTokenVerifier;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private com.ticks.auth.service.UserEventPublisher userEventPublisher;

    private LockoutProperties lockoutProperties;
    @Mock private MfaService mfaService;

    private AuthService authService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "user@test.com";
    private static final String PASSWORD = "password123";
    private static final String ACCESS_TOKEN = "access-token-value";
    private static final String REFRESH_TOKEN = "refresh-token-value";
    private static final long ACCESS_EXPIRATION = 900000L;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties("test-secret", ACCESS_EXPIRATION, 604800000L);
        lockoutProperties = new LockoutProperties(5, 15);
        authService = new AuthServiceImpl(
                authenticationManager,
                jwtService,
                refreshTokenRepository,
                userRepository,
                jwtProperties,
                userMapper,
                googleTokenVerifier,
                passwordEncoder,
                userEventPublisher,
                lockoutProperties,
                mfaService
        );
    }

    @Test
    void login_success() {
        LoginRequest request = new LoginRequest(EMAIL, PASSWORD);

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(USER_ID.toString());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);

        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", null, "Test User", null, UserStatus.OFFLINE);

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(USER_ID)).thenReturn(ACCESS_TOKEN);
        when(jwtService.generateRefreshToken(USER_ID)).thenReturn(REFRESH_TOKEN);
        when(userMapper.toAuthResponse(user, ACCESS_TOKEN, REFRESH_TOKEN, ACCESS_EXPIRATION))
                .thenReturn(new AuthResponse(ACCESS_TOKEN, REFRESH_TOKEN, ACCESS_EXPIRATION, USER_ID, EMAIL, "testuser", "Test User"));

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals(ACCESS_TOKEN, response.accessToken());
        assertEquals(REFRESH_TOKEN, response.refreshToken());
        assertEquals(ACCESS_EXPIRATION, response.expiresIn());
        assertEquals(USER_ID, response.userId());
        assertEquals(EMAIL, response.email());
        assertEquals("testuser", response.username());
        assertEquals("Test User", response.name());

        verify(refreshTokenRepository).save(any(RefreshTokenEntity.class));
    }

    @Test
    void login_deletedUser_throwsBadCredentials() {
        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", null, "Test User", null, UserStatus.OFFLINE);

        LoginRequest request = new LoginRequest(EMAIL, PASSWORD);

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(USER_ID.toString());

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        assertEquals(0, user.getFailedLoginAttempts());
        verify(userRepository, never()).save(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void login_invalidCredentials_throwsBadCredentials() {
        LoginRequest request = new LoginRequest(EMAIL, "wrongPassword");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void login_lockedAccount_throwsAccountLocked() {
        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", null, "Test User", null, UserStatus.OFFLINE);
        user.lockAccount(java.time.Duration.ofMinutes(15));

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest(EMAIL, PASSWORD);

        assertThrows(AccountLockedException.class, () -> authService.login(request));
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    void login_invalidCredentials_incrementsFailedAttempts() {
        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", null, "Test User", null, UserStatus.OFFLINE);

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequest request = new LoginRequest(EMAIL, PASSWORD);

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        assertEquals(1, user.getFailedLoginAttempts());
        verify(userRepository).save(user);
    }

    @Test
    void login_invalidCredentials_locksAccountAfterMaxAttempts() {
        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", null, "Test User", null, UserStatus.OFFLINE);
        user.incrementFailedLoginAttempts();
        user.incrementFailedLoginAttempts();
        user.incrementFailedLoginAttempts();
        user.incrementFailedLoginAttempts();

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequest request = new LoginRequest(EMAIL, PASSWORD);

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        assertTrue(user.isAccountLocked());
        assertEquals(5, user.getFailedLoginAttempts());
        verify(userRepository).save(user);
    }

    @Test
    void login_success_resetsFailedAttempts() {
        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", null, "Test User", null, UserStatus.OFFLINE);
        user.incrementFailedLoginAttempts();
        user.incrementFailedLoginAttempts();

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(USER_ID.toString());

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(USER_ID)).thenReturn(ACCESS_TOKEN);
        when(jwtService.generateRefreshToken(USER_ID)).thenReturn(REFRESH_TOKEN);
        when(userMapper.toAuthResponse(any(), any(), any(), anyLong()))
                .thenReturn(new AuthResponse(ACCESS_TOKEN, REFRESH_TOKEN, ACCESS_EXPIRATION, USER_ID, EMAIL, "testuser", "Test User"));

        LoginRequest request = new LoginRequest(EMAIL, PASSWORD);

        authService.login(request);

        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
    }

    @Test
    void refresh_success() {
        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", null, "Test User", null, UserStatus.OFFLINE);

        RefreshTokenEntity storedToken = new RefreshTokenEntity(USER_ID, REFRESH_TOKEN, LocalDateTime.now().plusDays(7));

        when(jwtService.isRefreshTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(USER_ID)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(USER_ID)).thenReturn("new-refresh");
        when(userMapper.toAuthResponse(user, "new-access", "new-refresh", ACCESS_EXPIRATION))
                .thenReturn(new AuthResponse("new-access", "new-refresh", ACCESS_EXPIRATION, USER_ID, EMAIL, "testuser", "Test User"));

        AuthResponse response = authService.refresh(REFRESH_TOKEN);

        assertNotNull(response);
        assertEquals("new-access", response.accessToken());
        assertEquals("new-refresh", response.refreshToken());

        assertTrue(storedToken.isRevoked());
        verify(refreshTokenRepository, times(2)).save(any(RefreshTokenEntity.class));
    }

    @Test
    void refresh_deletedUser_throwsInvalidToken() {
        RefreshTokenEntity storedToken = new RefreshTokenEntity(USER_ID, REFRESH_TOKEN, LocalDateTime.now().plusDays(7));

        when(jwtService.isRefreshTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
    }

    @Test
    void refresh_expiredToken_throwsInvalidToken() {
        when(jwtService.isRefreshTokenValid(REFRESH_TOKEN)).thenReturn(false);

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
        verify(refreshTokenRepository, never()).findByToken(any());
    }

    @Test
    void refresh_revokedToken_throwsInvalidToken() {
        RefreshTokenEntity storedToken = new RefreshTokenEntity(USER_ID, REFRESH_TOKEN, LocalDateTime.now().plusDays(7));
        storedToken.revoke();

        when(jwtService.isRefreshTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
    }

    @Test
    void refresh_tokenNotFound_throwsInvalidToken() {
        when(jwtService.isRefreshTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.empty());

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
    }

    @Test
    void refresh_dbExpiredToken_throwsInvalidToken() {
        RefreshTokenEntity storedToken = new RefreshTokenEntity(USER_ID, REFRESH_TOKEN, LocalDateTime.now().minusMinutes(1));

        when(jwtService.isRefreshTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
    }

    @Test
    void logout_success() {
        RefreshTokenEntity storedToken = new RefreshTokenEntity(USER_ID, REFRESH_TOKEN, LocalDateTime.now().plusDays(7));

        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));

        authService.logout(REFRESH_TOKEN);

        assertTrue(storedToken.isRevoked());
        verify(refreshTokenRepository).save(storedToken);
    }

    @Test
    void logout_unknownToken_doesNothing() {
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.empty());

        authService.logout(REFRESH_TOKEN);

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void loginWithGoogle_existingUser_linksAccount() {
        GoogleAuthRequest request = new GoogleAuthRequest("google-id-token");
        GoogleUserInfo googleUser = new GoogleUserInfo(EMAIL, "Test User", "https://avatar", "google-sub-123", true);
        UserEntity existing = new UserEntity(USER_ID, EMAIL, "testuser", "hash", "Test User", null, UserStatus.OFFLINE);

        when(googleTokenVerifier.verify("google-id-token")).thenReturn(googleUser);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);
        stubTokensFor(USER_ID);

        AuthResponse response = authService.loginWithGoogle(request);

        assertNotNull(response);
        assertEquals(ACCESS_TOKEN, response.accessToken());
        assertEquals(USER_ID, response.userId());
        assertEquals("google-sub-123", existing.getGoogleId());
        assertTrue(existing.isEmailVerified());
        verify(refreshTokenRepository).save(any(RefreshTokenEntity.class));
        verify(userEventPublisher, never()).publishRegistered(any());
    }

    @Test
    void loginWithGoogle_newUser_createsVerifiedAccount() {
        GoogleAuthRequest request = new GoogleAuthRequest("google-id-token");
        GoogleUserInfo googleUser = new GoogleUserInfo("new.user@example.test", "New User", "https://avatar", "google-sub-456", true);

        when(googleTokenVerifier.verify("google-id-token")).thenReturn(googleUser);
        when(userRepository.findByEmail("new.user@example.test")).thenReturn(Optional.empty());
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-placeholder");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateAccessToken(any())).thenReturn(ACCESS_TOKEN);
        when(jwtService.generateRefreshToken(any())).thenReturn(REFRESH_TOKEN);
        when(userMapper.toAuthResponse(any(UserEntity.class), eq(ACCESS_TOKEN), eq(REFRESH_TOKEN), eq(ACCESS_EXPIRATION)))
                .thenReturn(new AuthResponse(ACCESS_TOKEN, REFRESH_TOKEN, ACCESS_EXPIRATION, USER_ID, EMAIL, "testuser", "Test User"));

        AuthResponse response = authService.loginWithGoogle(request);

        assertNotNull(response);
        verify(userRepository).save(argThat(saved ->
                saved.isEmailVerified()
                && saved.getGoogleId().equals("google-sub-456")
                && saved.getUsername().startsWith("newuser")));
        verify(userEventPublisher).publishRegistered(any());
        verify(refreshTokenRepository).save(any(RefreshTokenEntity.class));
    }

    @Test
    void loginWithGoogle_invalidToken_throws() {
        GoogleAuthRequest request = new GoogleAuthRequest("bad-token");

        when(googleTokenVerifier.verify("bad-token")).thenThrow(new InvalidTokenException("error.oauth2.invalid_token"));

        assertThrows(InvalidTokenException.class, () -> authService.loginWithGoogle(request));
        verify(userRepository, never()).findByEmail(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void loginWithGoogle_usesStableSubjectWhenEmailChanges() {
        GoogleUserInfo googleUser = new GoogleUserInfo("changed@example.test", "Test User", null, "stable-subject", true);
        UserEntity existing = new UserEntity(USER_ID, EMAIL, "testuser", "hash", "Test User", null, UserStatus.OFFLINE);
        existing.linkGoogleAccount("stable-subject");
        when(googleTokenVerifier.verify("google-token")).thenReturn(googleUser);
        when(userRepository.findByGoogleId("stable-subject")).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);
        stubTokensFor(USER_ID);

        assertEquals(USER_ID, authService.loginWithGoogle(new GoogleAuthRequest("google-token")).userId());
        verify(userRepository, never()).findByEmail(anyString());
        verify(userEventPublisher, never()).publishRegistered(any());
    }

    @Test
    void loginWithGoogle_rejectsDifferentSubjectForLinkedEmail() {
        GoogleUserInfo googleUser = new GoogleUserInfo(EMAIL, "Test User", null, "different-subject", true);
        UserEntity existing = new UserEntity(USER_ID, EMAIL, "testuser", "hash", "Test User", null, UserStatus.OFFLINE);
        existing.linkGoogleAccount("original-subject");
        when(googleTokenVerifier.verify("google-token")).thenReturn(googleUser);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existing));

        assertThrows(InvalidTokenException.class, () -> authService.loginWithGoogle(new GoogleAuthRequest("google-token")));
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void loginWithGoogle_doesNotLinkAnEmailGoogleDoesNotControl() {
        GoogleUserInfo googleUser = new GoogleUserInfo(EMAIL, "Test User", null, "external-subject", false);
        UserEntity existing = new UserEntity(USER_ID, EMAIL, "testuser", "hash", "Test User", null, UserStatus.OFFLINE);
        when(googleTokenVerifier.verify("google-token")).thenReturn(googleUser);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existing));
        assertThrows(InvalidTokenException.class, () -> authService.loginWithGoogle(new GoogleAuthRequest("google-token")));
        assertNull(existing.getGoogleId());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void googleLoginAlsoRequiresMfaBeforeIssuingTokens() {
        UserEntity user = new UserEntity(USER_ID, EMAIL, "testuser", "hash", "Test User", null, UserStatus.OFFLINE);
        user.linkGoogleAccount("google-sub");
        when(googleTokenVerifier.verify("google-token"))
                .thenReturn(new GoogleUserInfo(EMAIL, "Test User", null, "google-sub", true));
        when(userRepository.findByGoogleId("google-sub")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(mfaService.isMfaEnabled(USER_ID)).thenReturn(true);
        when(mfaService.sendCode(USER_ID)).thenReturn(new com.ticks.auth.dto.response.MfaSendCodeResponse("challenge"));
        when(jwtService.generateMfaLoginToken(USER_ID, "challenge")).thenReturn("mfa-proof");
        AuthResponse response = authService.loginWithGoogle(new GoogleAuthRequest("google-token"));
        assertEquals("mfa-proof", response.mfaChallengeToken());
        assertNull(response.accessToken());
        verify(jwtService, never()).generateAccessToken(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    private void stubTokensFor(UUID userId) {
        UUID id = userId != null ? userId : USER_ID;
        when(jwtService.generateAccessToken(id)).thenReturn(ACCESS_TOKEN);
        when(jwtService.generateRefreshToken(id)).thenReturn(REFRESH_TOKEN);
        when(userMapper.toAuthResponse(any(UserEntity.class), eq(ACCESS_TOKEN), eq(REFRESH_TOKEN), eq(ACCESS_EXPIRATION)))
                .thenReturn(new AuthResponse(ACCESS_TOKEN, REFRESH_TOKEN, ACCESS_EXPIRATION, id, EMAIL, "testuser", "Test User"));
    }
}
