package com.ticks.auth.service.impl;

import com.ticks.auth.config.JwtProperties;
import com.ticks.auth.config.LockoutProperties;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.entity.RefreshTokenEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.exception.AccountLockedException;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.mapper.UserMapper;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.security.JwtService;
import com.ticks.auth.service.AuthService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtProperties jwtProperties;
    private final UserMapper userMapper;
    private final LockoutProperties lockoutProperties;

    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtProperties jwtProperties,
            UserMapper userMapper,
            LockoutProperties lockoutProperties
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtProperties = jwtProperties;
        this.userMapper = userMapper;
        this.lockoutProperties = lockoutProperties;
    }

    @Transactional
    @Override
    public AuthResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email()).orElse(null);

        if (user != null && user.isAccountLocked()) {
            long remainingMinutes = LocalDateTime.now().until(user.getLockedUntil(), ChronoUnit.MINUTES) + 1;
            throw new AccountLockedException("error.account.locked", remainingMinutes);
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
        } catch (BadCredentialsException e) {
            if (user != null) {
                handleFailedLogin(user);
            }
            throw e;
        }

        UUID userId = UUID.fromString(authentication.getName());
        UserEntity authenticatedUser = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("error.auth.invalid_credentials"));

        authenticatedUser.resetFailedLoginAttempts();
        userRepository.save(authenticatedUser);

        String accessToken = jwtService.generateAccessToken(userId);
        String refreshToken = jwtService.generateRefreshToken(userId);

        saveRefreshToken(userId, refreshToken);

        log.info("User {} logged in successfully", userId);

        return userMapper.toAuthResponse(authenticatedUser, accessToken, refreshToken, jwtProperties.accessTokenExpiration());
    }

    private void handleFailedLogin(UserEntity user) {
        user.incrementFailedLoginAttempts();
        if (user.getFailedLoginAttempts() >= lockoutProperties.maxAttempts()) {
            user.lockAccount(Duration.ofMinutes(lockoutProperties.lockDurationMinutes()));
            log.warn("Account locked for user {} due to {} failed attempts",
                    user.getId(), user.getFailedLoginAttempts());
        }
        userRepository.save(user);
    }

    @Transactional
    @Override
    public AuthResponse refresh(String refreshTokenValue) {
        UUID userId;
        try {
            if (!jwtService.isTokenValid(refreshTokenValue)) {
                throw new InvalidTokenException("error.token.expired_or_invalid");
            }
            userId = jwtService.extractUserId(refreshTokenValue);
        } catch (InvalidTokenException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidTokenException("error.token.invalid");
        }

        RefreshTokenEntity storedToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new InvalidTokenException("error.token.not_found"));

        if (storedToken.isRevoked()) {
            throw new InvalidTokenException("error.token.revoked");
        }

        if (storedToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidTokenException("error.token.expired");
        }

        storedToken.revoke();
        refreshTokenRepository.save(storedToken);

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidTokenException("error.user.not_found"));

        String newAccessToken = jwtService.generateAccessToken(userId);
        String newRefreshToken = jwtService.generateRefreshToken(userId);

        saveRefreshToken(userId, newRefreshToken);

        log.info("Tokens refreshed for user {}", userId);

        return userMapper.toAuthResponse(user, newAccessToken, newRefreshToken, jwtProperties.accessTokenExpiration());
    }

    @Transactional
    @Override
    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByToken(refreshTokenValue).ifPresent(token -> {
            token.revoke();
            refreshTokenRepository.save(token);
            log.info("Refresh token revoked for user {}", token.getUserId());
        });
    }

    private void saveRefreshToken(UUID userId, String tokenValue) {
        RefreshTokenEntity refreshToken = new RefreshTokenEntity(
                userId,
                tokenValue,
                LocalDateTime.now().plus(jwtProperties.refreshTokenExpiration(), ChronoUnit.MILLIS)
        );
        refreshTokenRepository.save(refreshToken);
    }
}
