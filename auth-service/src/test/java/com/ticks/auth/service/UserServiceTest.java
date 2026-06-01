package com.ticks.auth.service;

import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.exception.InvalidPasswordException;
import com.ticks.auth.exception.UserAlreadyDeletedException;
import com.ticks.auth.mapper.UserMapper;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.RoleRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.entity.Role;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private RoleRepository roleRepository;

    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userService = new UserService(userRepository, passwordEncoder, userMapper, refreshTokenRepository, roleRepository);
    }

    @Test
    void isUsernameAvailable_returnsTrue_whenNotTaken() {
        when(userRepository.existsByUsernameIgnoreCase("new_user")).thenReturn(false);

        UsernameAvailabilityResponse response = userService.isUsernameAvailable("new_user");

        assertTrue(response.available());
        verify(userRepository).existsByUsernameIgnoreCase("new_user");
    }

    @Test
    void isUsernameAvailable_returnsFalse_whenTaken() {
        when(userRepository.existsByUsernameIgnoreCase("taken_user")).thenReturn(true);

        UsernameAvailabilityResponse response = userService.isUsernameAvailable("taken_user");

        assertFalse(response.available());
        verify(userRepository).existsByUsernameIgnoreCase("taken_user");
    }

    @Test
    void createUserSucceeds() {
        RegisterRequest request = new RegisterRequest("john_doe", "john@test.com", "password123", "John Doe");
        UUID userId = UUID.randomUUID();

        when(userRepository.existsByUsernameIgnoreCase("john_doe")).thenReturn(false);
        when(userRepository.existsByEmail("john@test.com")).thenReturn(false);
        Role memberRole = new Role();
        memberRole.setName("MEMBER");
        when(roleRepository.findByNameIgnoreCase("MEMBER")).thenReturn(Optional.of(memberRole));

        User mappedUser = new User();
        mappedUser.setUsername("john_doe");
        mappedUser.setEmail("john@test.com");
        mappedUser.setPasswordHash("password123");
        mappedUser.setName("John Doe");
        when(userMapper.toEntity(request)).thenReturn(mappedUser);

        User savedUser = new User();
        savedUser.setId(userId);
        savedUser.setUsername("john_doe");
        savedUser.setEmail("john@test.com");
        savedUser.setName("John Doe");

        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserResponse expectedResponse = new UserResponse(
                userId, "john_doe", "john@test.com", "John Doe",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(User.class))).thenReturn(expectedResponse);

        UserResponse response = userService.createUser(request);

        assertNotNull(response);
        assertEquals("john_doe", response.username());
        assertEquals("john@test.com", response.email());
        verify(roleRepository).findByNameIgnoreCase("MEMBER");
        verify(userRepository).save(argThat(user -> user.getRole() != null
                && "MEMBER".equals(user.getRole().getName())));
    }

    @Test
    void createUserThrowsWhenUsernameExists() {
        RegisterRequest request = new RegisterRequest("john_doe", "john@test.com", "password123", "John Doe");

        when(userRepository.existsByUsernameIgnoreCase("john_doe")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> userService.createUser(request));
        assertTrue(ex.getMessage().contains("john_doe"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createUserThrowsWhenEmailExists() {
        RegisterRequest request = new RegisterRequest("jane_doe", "john@test.com", "password123", "Jane Doe");

        when(userRepository.existsByUsernameIgnoreCase("jane_doe")).thenReturn(false);
        when(userRepository.existsByEmail("john@test.com")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> userService.createUser(request));
        assertTrue(ex.getMessage().contains("john@test.com"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateUsernameSucceeds() {
        UUID userId = UUID.randomUUID();
        String oldUsername = "old_user";
        String newUsername = "new_user";
        UpdateUsernameRequest request = new UpdateUsernameRequest(newUsername);

        User existingUser = new User();
        existingUser.setId(userId);
        existingUser.setUsername(oldUsername);
        existingUser.setEmail("user@test.com");
        existingUser.setName("Test User");

        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByUsernameIgnoreCase(newUsername)).thenReturn(false);

        doAnswer(invocation -> {
            ((User) invocation.getArgument(0)).setUsername(newUsername);
            return null;
        }).when(userMapper).updateUsername(any(User.class), any(UpdateUsernameRequest.class));

        User savedUser = new User();
        savedUser.setId(userId);
        savedUser.setUsername(newUsername);
        savedUser.setEmail("user@test.com");
        savedUser.setName("Test User");

        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserResponse expectedResponse = new UserResponse(
                userId, newUsername, "user@test.com", "Test User",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(User.class))).thenReturn(expectedResponse);

        UserResponse response = userService.updateUsername(userId, request);

        assertNotNull(response);
        assertEquals(newUsername, response.username());
        verify(userRepository).save(argThat(user ->
                user.getUsername().equals(newUsername)
        ));
    }

    @Test
    void updateUsernameThrowsWhenUserNotFound() {
        UUID userId = UUID.randomUUID();
        UpdateUsernameRequest request = new UpdateUsernameRequest("new_user");

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.updateUsername(userId, request));
        assertTrue(ex.getMessage().contains("User not found"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateUsernameThrowsWhenUsernameTaken() {
        UUID userId = UUID.randomUUID();
        UpdateUsernameRequest request = new UpdateUsernameRequest("taken_user");

        User existingUser = new User();
        existingUser.setId(userId);
        existingUser.setUsername("current_user");
        existingUser.setEmail("user@test.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByUsernameIgnoreCase("taken_user")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> userService.updateUsername(userId, request));
        assertTrue(ex.getMessage().contains("taken_user"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateUsernameSucceedsWhenSameUsername() {
        UUID userId = UUID.randomUUID();
        String username = "same_user";
        UpdateUsernameRequest request = new UpdateUsernameRequest(username);

        User existingUser = new User();
        existingUser.setId(userId);
        existingUser.setUsername(username);
        existingUser.setEmail("user@test.com");
        existingUser.setName("Test User");

        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));

        doAnswer(invocation -> {
            ((User) invocation.getArgument(0)).setUsername(request.username());
            return null;
        }).when(userMapper).updateUsername(any(User.class), any(UpdateUsernameRequest.class));

        when(userRepository.save(any(User.class))).thenReturn(existingUser);

        UserResponse expectedResponse = new UserResponse(
                userId, username, "user@test.com", "Test User",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(User.class))).thenReturn(expectedResponse);

        UserResponse response = userService.updateUsername(userId, request);

        assertNotNull(response);
        assertEquals(username, response.username());
        verify(userRepository, never()).existsByUsernameIgnoreCase(anyString());
    }

    @Test
    void softDeleteUser_success() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setUsername("testuser");
        user.setDeleted(false);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        userService.softDeleteUser(userId);

        assertTrue(Boolean.TRUE.equals(user.getDeleted()));
        assertNotNull(user.getDeletedAt());
        verify(userRepository).save(user);
        verify(refreshTokenRepository).revokeAllByUserId(userId);
    }

    @Test
    void softDeleteUser_throws404_whenNotFound() {
        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.softDeleteUser(userId));
        assertTrue(ex.getMessage().contains("User not found"));
        verify(userRepository, never()).save(any());
        verify(refreshTokenRepository, never()).revokeAllByUserId(any());
    }

    @Test
    void softDeleteUser_throws409_whenAlreadyDeleted() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setDeleted(true);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserAlreadyDeletedException ex = assertThrows(UserAlreadyDeletedException.class,
                () -> userService.softDeleteUser(userId));
        assertTrue(ex.getMessage().contains("already deleted"));
        verify(userRepository, never()).save(any());
        verify(refreshTokenRepository, never()).revokeAllByUserId(any());
    }

    @Test
    void createUserEncodesPassword() {
        RegisterRequest request = new RegisterRequest("john_doe", "john@test.com", "password123", "John Doe");

        when(userRepository.existsByUsernameIgnoreCase("john_doe")).thenReturn(false);
        when(userRepository.existsByEmail("john@test.com")).thenReturn(false);
        Role memberRole = new Role();
        memberRole.setName("MEMBER");
        when(roleRepository.findByNameIgnoreCase("MEMBER")).thenReturn(Optional.of(memberRole));

        User mappedUser = new User();
        mappedUser.setUsername("john_doe");
        mappedUser.setEmail("john@test.com");
        mappedUser.setPasswordHash("password123");
        mappedUser.setName("John Doe");
        when(userMapper.toEntity(request)).thenReturn(mappedUser);

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse expectedResponse = new UserResponse(
                UUID.randomUUID(), "john_doe", "john@test.com", "John Doe",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(User.class))).thenReturn(expectedResponse);

        userService.createUser(request);

        verify(userRepository).save(argThat(user ->
                user.getPasswordHash() != null &&
                !user.getPasswordHash().equals("password123") &&
                passwordEncoder.matches("password123", user.getPasswordHash()) &&
                user.getRole() != null &&
                "MEMBER".equals(user.getRole().getName())
        ));
    }

    @Test
    void changePassword_success() {
        UUID userId = UUID.randomUUID();
        String currentPassword = "oldPass123";
        String newPassword = "newPass456";
        ChangePasswordRequest request = new ChangePasswordRequest(currentPassword, newPassword);

        User user = new User();
        user.setId(userId);
        user.setPasswordHash(passwordEncoder.encode(currentPassword));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        userService.changePassword(userId, request);

        assertTrue(passwordEncoder.matches(newPassword, user.getPasswordHash()));
        verify(userRepository).save(user);
    }

    @Test
    void changePassword_throws_whenCurrentPasswordIncorrect() {
        UUID userId = UUID.randomUUID();
        ChangePasswordRequest request = new ChangePasswordRequest("wrongPassword", "newPass456");

        User user = new User();
        user.setId(userId);
        user.setPasswordHash(passwordEncoder.encode("correctPassword"));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        InvalidPasswordException ex = assertThrows(InvalidPasswordException.class,
                () -> userService.changePassword(userId, request));
        assertTrue(ex.getMessage().contains("incorrect"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_throws_whenUserNotFound() {
        UUID userId = UUID.randomUUID();
        ChangePasswordRequest request = new ChangePasswordRequest("oldPass123", "newPass456");

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.changePassword(userId, request));
        assertTrue(ex.getMessage().contains("User not found"));
        verify(userRepository, never()).save(any());
    }
}
