package com.ticks.auth.service.impl;

import com.ticks.auth.dto.request.ChangePasswordRequest;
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
import com.ticks.auth.exception.NotFoundException;
import com.ticks.auth.mapper.UserMapper;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.UserEventPublisher;
import com.ticks.auth.service.UserService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserEventPublisher userEventPublisher;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           UserMapper userMapper, RefreshTokenRepository refreshTokenRepository,
                           UserEventPublisher userEventPublisher) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userEventPublisher = userEventPublisher;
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
        if (!userRepository.findByUsernameIgnoreCase(request.username()).isEmpty()) {
            throw new DuplicateResourceException("error.duplicate.username", request.username());
        }

        if (userRepository.existsByEmail(request.email())) {
            UserEntity existing = userRepository.findByEmail(request.email()).orElseThrow();
            return userMapper.toResponse(existing);
        }

        UserEntity user = new UserEntity(null, request.email(), request.username(),
                passwordEncoder.encode(request.password()), request.name(), null, UserStatus.OFFLINE);
        user.assignRole(WorkspaceRole.MEMBER.name());

        user = userRepository.save(user);
        UserResponse response = userMapper.toResponse(user);
        userEventPublisher.publishRegistered(response);
        return response;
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
