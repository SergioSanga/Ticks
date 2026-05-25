package com.ticks.auth.service;

import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.mapper.UserMapper;
import com.ticks.auth.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createUser(RegisterRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new DuplicateResourceException("Username", request.username());
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email", request.email());
        }

        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setName(request.name());

        user = userRepository.save(user);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateUsername(UUID userId, UpdateUsernameRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        String newUsername = request.username();

        if (!user.getUsername().equalsIgnoreCase(newUsername)
                && userRepository.existsByUsernameIgnoreCase(newUsername)) {
            throw new DuplicateResourceException("Username", newUsername);
        }

        user.setUsername(newUsername);
        user = userRepository.save(user);
        return userMapper.toResponse(user);
    }
}
