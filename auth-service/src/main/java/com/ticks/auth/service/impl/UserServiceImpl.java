package com.ticks.auth.service.impl;

import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.config.EmailVerificationProperties;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.RefreshTokenEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.UserStatus;
import com.ticks.auth.enums.WorkspaceRole;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.exception.InvalidPasswordException;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.exception.NotFoundException;
import com.ticks.auth.exception.VerificationRateLimitException;
import com.ticks.auth.mapper.UserMapper;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.security.JwtService;
import com.ticks.auth.service.EmailService;
import com.ticks.auth.service.UserEventPublisher;
import com.ticks.auth.service.UserService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);
    private static final String VERIFICATION_TOKEN_TYPE = "email_verification";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserEventPublisher userEventPublisher;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final EmailVerificationProperties emailVerificationProperties;
    private final com.ticks.auth.service.MfaService mfaService;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           UserMapper userMapper, RefreshTokenRepository refreshTokenRepository,
                           UserEventPublisher userEventPublisher, JwtService jwtService,
                           EmailService emailService,
                           EmailVerificationProperties emailVerificationProperties,
                           com.ticks.auth.service.MfaService mfaService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userEventPublisher = userEventPublisher;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.emailVerificationProperties = emailVerificationProperties;
        this.mfaService = mfaService;
    }

    @Transactional(readOnly = true)
    @Override
    public List<UserResponse> getUsersBatch(List<UUID> userIds) {
        return userRepository.findAllById(userIds).stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<UserResponse> getUsersByUsernames(List<String> usernames) {
        return usernames.stream()
                .map(userRepository::findByUsername)
                .flatMap(java.util.Optional::stream)
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public UserResponse getUserById(UUID userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("error.user.not_found"));
        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    @Override
    public UsernameAvailabilityResponse isUsernameAvailable(String username) {
        boolean exists = !userRepository.findByUsernameIgnoreCase(username).isEmpty();
        return new UsernameAvailabilityResponse(!exists);
    }

    @Transactional
    @Override
    public UserResponse createUser(RegisterRequest request) {
        String email = com.ticks.auth.util.Emails.normalize(request.email());

        if (!userRepository.findByUsernameIgnoreCase(request.username()).isEmpty()) {
            throw new DuplicateResourceException("error.duplicate.username", request.username());
        }

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("error.duplicate.email", email);
        }

        UserEntity user = new UserEntity(null, email, request.username(),
                passwordEncoder.encode(request.password()), request.name(), null, UserStatus.OFFLINE);
        user.assignRole(WorkspaceRole.MEMBER.name());

        user = userRepository.save(user);

        sendVerificationEmail(user);

        UserResponse response = userMapper.toResponse(user);
        userEventPublisher.publishRegistered(response);
        return response;
    }

    @Transactional
    @Override
    public void verifyEmail(String token) {
        if (!jwtService.isTokenValid(token)) {
            throw new InvalidTokenException("error.email.verify_invalid");
        }

        String type = jwtService.extractClaim(token, claims -> claims.get("type", String.class));
        if (!VERIFICATION_TOKEN_TYPE.equals(type)) {
            throw new InvalidTokenException("error.email.verify_invalid");
        }

        UUID userId = jwtService.extractUserId(token);
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("error.user.not_found"));

        if (user.isEmailVerified()) {
            return;
        }

        user.markEmailVerified();
        userRepository.save(user);
        log.info("Email verified for user {}", userId);
    }

    @Transactional
    @Override
    public void resendVerification(String email) {
        UserEntity user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return;
        }

        if (user.isEmailVerified()) {
            return;
        }

        if (user.getLastVerificationSentAt() != null
                && user.getLastVerificationSentAt()
                        .plusSeconds(emailVerificationProperties.resendCooldownSeconds())
                        .isAfter(LocalDateTime.now())) {
            throw new VerificationRateLimitException("error.email.verify_rate_limit");
        }

        sendVerificationEmail(user);
    }

    private void sendVerificationEmail(UserEntity user) {
        String token = jwtService.generateVerificationToken(user.getId());
        emailService.sendVerificationEmail(user.getEmail(), token);
        user.updateLastVerificationSentAt(LocalDateTime.now());
    }

    @Transactional
    @Override
    public UserResponse updateUsername(UUID userId, UpdateUsernameRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("error.user.not_found"));

        if (!user.getUsername().equalsIgnoreCase(request.username())
                && !userRepository.findByUsernameIgnoreCase(request.username()).isEmpty()) {
            throw new DuplicateResourceException("error.duplicate.username", request.username());
        }

        user.changeUsername(request.username());
        user = userRepository.save(user);
        UserResponse response = userMapper.toResponse(user);
        userEventPublisher.publishUpdated(response);
        return response;
    }

    @Transactional
    @Override
    public void softDeleteUser(UUID id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.user.not_found"));

        user.delete();
        userRepository.save(user);

        List<RefreshTokenEntity> tokens = refreshTokenRepository.findByUserIdAndRevokedFalse(id);
        tokens.forEach(RefreshTokenEntity::revoke);
        refreshTokenRepository.saveAll(tokens);
        userEventPublisher.publishDeleted(id);
    }

    @Transactional
    @Override
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("error.user.not_found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidPasswordException("error.password.incorrect");
        }

        user.changePassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        mfaService.invalidateChallenges(userId);
    }

    @Transactional
    @Override
    public UserResponse updateStatus(UUID userId, UserStatus status) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("error.user.not_found"));

        user.updateStatus(status);
        user = userRepository.save(user);
        return userMapper.toResponse(user);
    }
}
