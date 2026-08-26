package com.ticks.auth.service;

import com.ticks.auth.config.JwtProperties;
import com.ticks.auth.config.LockoutProperties;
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

    @Mock
    private JwtProperties jwtProperties;

    @Mock
    private UserMapper userMapper;

    @Mock
    private LockoutProperties lockoutProperties;

    private AuthService authService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "user@test.com";
    private static final String PASSWORD = "password123";
    private static final String ACCESS_TOKEN = "access-token-value";
    private static final String REFRESH_TOKEN = "refresh-token-value";
    private static final long ACCESS_EXPIRATION = 900000L;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(
                authenticationManager,
                jwtService,
                refreshTokenRepository,
                userRepository,
                jwtProperties,
                userMapper,
                lockoutProperties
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
        when(jwtProperties.accessTokenExpiration()).thenReturn(ACCESS_EXPIRATION);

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

        when(lockoutProperties.maxAttempts()).thenReturn(5);
        when(lockoutProperties.lockDurationMinutes()).thenReturn(15);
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
        when(jwtProperties.accessTokenExpiration()).thenReturn(ACCESS_EXPIRATION);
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

        when(jwtService.isTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(USER_ID)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(USER_ID)).thenReturn("new-refresh");
        when(jwtProperties.accessTokenExpiration()).thenReturn(ACCESS_EXPIRATION);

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

        when(jwtService.isTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
    }

    @Test
    void refresh_expiredToken_throwsInvalidToken() {
        when(jwtService.isTokenValid(REFRESH_TOKEN)).thenReturn(false);

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
        verify(refreshTokenRepository, never()).findByToken(any());
    }

    @Test
    void refresh_revokedToken_throwsInvalidToken() {
        RefreshTokenEntity storedToken = new RefreshTokenEntity(USER_ID, REFRESH_TOKEN, LocalDateTime.now().plusDays(7));
        storedToken.revoke();

        when(jwtService.isTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.of(storedToken));

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
    }

    @Test
    void refresh_tokenNotFound_throwsInvalidToken() {
        when(jwtService.isTokenValid(REFRESH_TOKEN)).thenReturn(true);
        when(jwtService.extractUserId(REFRESH_TOKEN)).thenReturn(USER_ID);
        when(refreshTokenRepository.findByToken(REFRESH_TOKEN)).thenReturn(Optional.empty());

        assertThrows(InvalidTokenException.class, () -> authService.refresh(REFRESH_TOKEN));
    }

    @Test
    void refresh_dbExpiredToken_throwsInvalidToken() {
        RefreshTokenEntity storedToken = new RefreshTokenEntity(USER_ID, REFRESH_TOKEN, LocalDateTime.now().minusMinutes(1));

        when(jwtService.isTokenValid(REFRESH_TOKEN)).thenReturn(true);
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
}
