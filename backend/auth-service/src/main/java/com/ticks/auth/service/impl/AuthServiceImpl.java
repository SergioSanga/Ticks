package com.ticks.auth.service.impl;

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
import com.ticks.auth.service.AuthService;
import com.ticks.auth.service.MfaService;
import com.ticks.auth.service.UserEventPublisher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private final GoogleTokenVerifier googleTokenVerifier;
    private final PasswordEncoder passwordEncoder;
    private final UserEventPublisher userEventPublisher;
    private final LockoutProperties lockoutProperties;
    private final MfaService mfaService;

    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtProperties jwtProperties,
            UserMapper userMapper,
            GoogleTokenVerifier googleTokenVerifier,
            PasswordEncoder passwordEncoder,
            UserEventPublisher userEventPublisher,
            LockoutProperties lockoutProperties,
            MfaService mfaService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtProperties = jwtProperties;
        this.userMapper = userMapper;
        this.googleTokenVerifier = googleTokenVerifier;
        this.passwordEncoder = passwordEncoder;
        this.userEventPublisher = userEventPublisher;
        this.lockoutProperties = lockoutProperties;
        this.mfaService = mfaService;
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    @Override
    public AuthResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email())
                .or(() -> userRepository.findByUsername(request.email()))
                .orElse(null);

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

        if (mfaService.isMfaEnabled(userId)) {
            return beginMfa(userId);
        }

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
    public AuthResponse loginWithGoogle(GoogleAuthRequest request) {
        GoogleUserInfo googleUser = googleTokenVerifier.verify(request.token());
        String googleEmail = com.ticks.auth.util.Emails.normalize(googleUser.email());

        UserEntity user = userRepository.findByGoogleId(googleUser.subject())
                .or(() -> userRepository.findByEmail(googleEmail))
                .map(existing -> linkGoogleAccount(existing, googleUser))
                .orElseGet(() -> createGoogleUser(googleUser, googleEmail));

        if (mfaService.isMfaEnabled(user.getId())) {
            return beginMfa(user.getId());
        }

        String accessToken = jwtService.generateAccessToken(user.getId());
        String refreshToken = jwtService.generateRefreshToken(user.getId());

        saveRefreshToken(user.getId(), refreshToken);

        log.info("User {} logged in with Google", user.getId());

        return userMapper.toAuthResponse(user, accessToken, refreshToken, jwtProperties.accessTokenExpiration());
    }

    private AuthResponse beginMfa(UUID userId) {
        String challenge = mfaService.sendCode(userId).challengeToken();
        return AuthResponse.mfaRequired(jwtService.generateMfaLoginToken(userId, challenge));
    }

    @Transactional(noRollbackFor = InvalidTokenException.class)
    @Override
    public AuthResponse completeMfa(String challengeToken, String code) {
        String challenge;
        UUID userId;
        try {
            challenge = jwtService.extractMfaChallenge(challengeToken);
            userId = jwtService.extractUserId(challengeToken);
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
            throw new InvalidTokenException("error.token.expired_or_invalid");
        }
        if (challenge == null || !mfaService.isMfaEnabled(userId)) {
            throw new InvalidTokenException("error.mfa.no_challenge");
        }
        var verification = mfaService.verifyCode(challenge, code);
        if (!verification.valid() || !userId.toString().equals(verification.userId())) {
            throw new InvalidTokenException(verification.error() != null ? verification.error() : "error.mfa.no_challenge");
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidTokenException("error.user.not_found"));
        String accessToken = jwtService.generateAccessToken(userId);
        String refreshToken = jwtService.generateRefreshToken(userId);
        saveRefreshToken(userId, refreshToken);
        return userMapper.toAuthResponse(user, accessToken, refreshToken, jwtProperties.accessTokenExpiration());
    }

    @Transactional
    @Override
    public AuthResponse resendMfa(String challengeToken) {
        String challenge;
        UUID userId;
        try {
            challenge = jwtService.extractMfaChallenge(challengeToken);
            userId = jwtService.extractUserId(challengeToken);
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
            throw new InvalidTokenException("error.token.expired_or_invalid");
        }
        if (!mfaService.isMfaEnabled(userId) || !mfaService.canResendChallenge(userId, challenge)) {
            throw new InvalidTokenException("error.mfa.no_challenge");
        }
        return beginMfa(userId);
    }

    private UserEntity linkGoogleAccount(UserEntity existing, GoogleUserInfo googleUser) {
        if (existing.getGoogleId() != null && !existing.getGoogleId().isBlank()
                && !existing.getGoogleId().equals(googleUser.subject())) {
            throw new InvalidTokenException("error.oauth2.invalid_token");
        }
        if (existing.getGoogleId() == null || existing.getGoogleId().isBlank()) {
            if (!googleUser.authoritativeEmail()) {
                throw new InvalidTokenException("error.oauth2.linking_requires_login");
            }
            existing.linkGoogleAccount(googleUser.subject());
            log.info("Linked Google account to existing user {}", existing.getId());
        }
        if (existing.getAvatarUrl() == null && googleUser.picture() != null) {
            existing.updateAvatar(googleUser.picture());
        }
        if (googleUser.authoritativeEmail() && com.ticks.auth.util.Emails.same(existing.getEmail(), googleUser.email())) {
            existing.markEmailVerified();
        }
        return userRepository.save(existing);
    }

    private UserEntity createGoogleUser(GoogleUserInfo googleUser, String googleEmail) {
        String displayName = googleUser.name() != null && !googleUser.name().isBlank()
                ? googleUser.name()
                : googleEmail.split("@")[0];

        UserEntity user = new UserEntity(
                null,
                googleEmail,
                generateUsername(googleEmail),
                passwordEncoder.encode(UUID.randomUUID().toString()),
                displayName,
                googleUser.picture(),
                UserStatus.OFFLINE
        );
        user.markEmailVerified();
        user.linkGoogleAccount(googleUser.subject());

        UserEntity saved = userRepository.save(user);
        userEventPublisher.publishRegistered(userMapper.toResponse(saved));
        log.info("Created new user {} from Google login", saved.getId());
        return saved;
    }

    private String generateUsername(String email) {
        String base = sanitizeUsernameBase(email.split("@")[0]);
        String candidate = base;
        while (userRepository.existsByUsername(candidate)) {
            candidate = base + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
        return candidate;
    }

    private String sanitizeUsernameBase(String raw) {
        String cleaned = raw.replaceAll("[^a-zA-Z0-9_-]", "");
        if (cleaned.length() > 40) {
            cleaned = cleaned.substring(0, 40);
        }
        return cleaned.isBlank() ? "user" : cleaned;
    }

    @Transactional
    @Override
    public AuthResponse refresh(String refreshTokenValue) {
        UUID userId;
        try {
            if (!jwtService.isRefreshTokenValid(refreshTokenValue)) {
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
