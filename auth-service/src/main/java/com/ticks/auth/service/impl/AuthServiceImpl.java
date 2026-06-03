package com.ticks.auth.service.impl;

import com.ticks.auth.config.JwtProperties;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.entity.RefreshToken;
import com.ticks.auth.entity.User;
import com.ticks.auth.enums.WorkspaceRole;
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

    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtProperties jwtProperties,
            UserMapper userMapper
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtProperties = jwtProperties;
        this.userMapper = userMapper;
    }

    @Transactional
    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        UUID userId = UUID.fromString(authentication.getName());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new BadCredentialsException("User is deleted");
        }

        String accessToken = jwtService.generateAccessToken(userId, resolveRole(user));
        String refreshToken = jwtService.generateRefreshToken(userId);

        saveRefreshToken(userId, refreshToken);

        log.info("User {} logged in successfully", userId);

        return userMapper.toAuthResponse(user, accessToken, refreshToken, jwtProperties.accessTokenExpiration());
    }

    @Transactional
    @Override
    public AuthResponse refresh(String refreshTokenValue) {
        UUID userId;
        try {
            if (!jwtService.isTokenValid(refreshTokenValue)) {
                throw new InvalidTokenException("Refresh token is expired or invalid");
            }
            userId = jwtService.extractUserId(refreshTokenValue);
        } catch (InvalidTokenException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidTokenException("Refresh token is invalid");
        }

        RefreshToken storedToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new InvalidTokenException("Refresh token not found"));

        if (storedToken.isRevoked()) {
            throw new InvalidTokenException("Refresh token has been revoked");
        }

        if (storedToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidTokenException("Refresh token has expired");
        }

        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidTokenException("User not found"));

        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new InvalidTokenException("User is deleted");
        }

        String newAccessToken = jwtService.generateAccessToken(userId, resolveRole(user));
        String newRefreshToken = jwtService.generateRefreshToken(userId);

        saveRefreshToken(userId, newRefreshToken);

        log.info("Tokens refreshed for user {}", userId);

        return userMapper.toAuthResponse(user, newAccessToken, newRefreshToken, jwtProperties.accessTokenExpiration());
    }

    @Transactional
    @Override
    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByToken(refreshTokenValue).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
            log.info("Refresh token revoked for user {}", token.getUserId());
        });
    }

    private void saveRefreshToken(UUID userId, String tokenValue) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setToken(tokenValue);
        refreshToken.setExpiresAt(LocalDateTime.now().plus(jwtProperties.refreshTokenExpiration(), ChronoUnit.MILLIS));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);
    }

    private String resolveRole(User user) {
        if (user.getRoleName() != null && !user.getRoleName().isBlank()) {
            return user.getRoleName();
        }
        return WorkspaceRole.MEMBER.name();
    }
}
