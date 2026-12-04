package com.ticks.auth.service;

import com.ticks.auth.config.EmailVerificationProperties;
import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.RefreshTokenEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.UserStatus;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.exception.InvalidPasswordException;
import com.ticks.auth.exception.NotFoundException;
import com.ticks.auth.exception.VerificationRateLimitException;
import com.ticks.auth.mapper.UserMapper;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.security.JwtService;
import com.ticks.auth.service.impl.UserServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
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

    @Mock private UserEventPublisher userEventPublisher;
    @Mock private JwtService jwtService;
    @Mock private EmailService emailService;
    @Mock private MfaService mfaService;

    private PasswordEncoder passwordEncoder;
    private UserService userService;
    private EmailVerificationProperties emailVerificationProperties;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        emailVerificationProperties = new EmailVerificationProperties(
                "http://localhost:4200", 10, 60);
        userService = new UserServiceImpl(userRepository, passwordEncoder, userMapper,
                refreshTokenRepository, userEventPublisher, jwtService, emailService,
                emailVerificationProperties, mfaService);
    }

    @Test
    void isUsernameAvailable_returnsTrue_whenNotTaken() {
        when(userRepository.findByUsernameIgnoreCase("new_user")).thenReturn(Collections.emptyList());

        UsernameAvailabilityResponse response = userService.isUsernameAvailable("new_user");

        assertTrue(response.available());
        verify(userRepository).findByUsernameIgnoreCase("new_user");
    }

    @Test
    void isUsernameAvailable_returnsFalse_whenTaken() {
        when(userRepository.findByUsernameIgnoreCase("taken_user")).thenReturn(List.of(mock(UserEntity.class)));

        UsernameAvailabilityResponse response = userService.isUsernameAvailable("taken_user");

        assertFalse(response.available());
        verify(userRepository).findByUsernameIgnoreCase("taken_user");
    }

    @Test
    void createUserSucceeds() {
        RegisterRequest request = new RegisterRequest("john_doe", "john@test.com", "password123", "John Doe");
        UUID userId = UUID.randomUUID();

        when(userRepository.findByUsernameIgnoreCase("john_doe")).thenReturn(Collections.emptyList());
        when(userRepository.existsByEmail("john@test.com")).thenReturn(false);

        UserEntity savedUser = new UserEntity(userId, "john@test.com", "john_doe", null, "John Doe", null, UserStatus.OFFLINE);
        when(userRepository.save(any(UserEntity.class))).thenReturn(savedUser);
        when(jwtService.generateVerificationToken(any())).thenReturn("test-verification-token");
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString());

        UserResponse expectedResponse = new UserResponse(
                userId, "john_doe", "john@test.com", "John Doe",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(UserEntity.class))).thenReturn(expectedResponse);

        UserResponse response = userService.createUser(request);

        assertNotNull(response);
        assertEquals("john_doe", response.username());
        assertEquals("john@test.com", response.email());
        verify(userRepository).save(argThat(user -> "MEMBER".equals(user.getRoleName())));
        verify(jwtService).generateVerificationToken(userId);
        verify(emailService).sendVerificationEmail(eq("john@test.com"), anyString());
        verify(userEventPublisher).publishRegistered(expectedResponse);
    }

    @Test
    void createUserThrowsWhenUsernameExists() {
        RegisterRequest request = new RegisterRequest("john_doe", "john@test.com", "password123", "John Doe");

        when(userRepository.findByUsernameIgnoreCase("john_doe")).thenReturn(List.of(mock(UserEntity.class)));

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> userService.createUser(request));
        assertTrue(ex.getArgs()[0].equals("john_doe"));
        verify(userRepository, never()).save(any(UserEntity.class));
    }

    @Test
    void createUserThrowsWhenEmailExists() {
        RegisterRequest request = new RegisterRequest("jane_doe", "existing@test.com", "password123", "Jane Doe");

        when(userRepository.findByUsernameIgnoreCase("jane_doe")).thenReturn(Collections.emptyList());
        when(userRepository.existsByEmail("existing@test.com")).thenReturn(true);

        DuplicateResourceException exception = assertThrows(
                DuplicateResourceException.class,
                () -> userService.createUser(request));

        assertEquals("existing@test.com", exception.getArgs()[0]);
        verify(userRepository, never()).save(any(UserEntity.class));
        verify(userEventPublisher, never()).publishRegistered(any());
    }

    @Test
    void resendVerificationSendsEmailForUnverifiedUser() {
        UserEntity user = new UserEntity(
                UUID.randomUUID(), "user@test.com", "user", null, "User", null,
                UserStatus.OFFLINE);
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(jwtService.generateVerificationToken(user.getId())).thenReturn("verification-token");

        userService.resendVerification("user@test.com");

        verify(emailService).sendVerificationEmail("user@test.com", "verification-token");
        assertNotNull(user.getLastVerificationSentAt());
    }

    @Test
    void resendVerificationRejectsRequestsDuringCooldown() {
        UserEntity user = new UserEntity(
                UUID.randomUUID(), "user@test.com", "user", null, "User", null,
                UserStatus.OFFLINE);
        user.updateLastVerificationSentAt(LocalDateTime.now());
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));

        assertThrows(
                VerificationRateLimitException.class,
                () -> userService.resendVerification("user@test.com"));

        verify(emailService, never()).sendVerificationEmail(anyString(), anyString());
    }

    @Test
    void updateUsernameSucceeds() {
        UUID userId = UUID.randomUUID();
        String oldUsername = "old_user";
        String newUsername = "new_user";
        UpdateUsernameRequest request = new UpdateUsernameRequest(newUsername);

        UserEntity existingUser = new UserEntity(userId, "user@test.com", oldUsername, null, "Test User", null, UserStatus.OFFLINE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(userRepository.findByUsernameIgnoreCase(newUsername)).thenReturn(Collections.emptyList());
        when(userRepository.save(any(UserEntity.class))).thenReturn(existingUser);

        UserResponse expectedResponse = new UserResponse(
                userId, newUsername, "user@test.com", "Test User",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(UserEntity.class))).thenReturn(expectedResponse);

        UserResponse response = userService.updateUsername(userId, request);

        assertNotNull(response);
        assertEquals(newUsername, response.username());
        verify(userRepository).save(argThat(user -> user.getUsername().equals(newUsername)));
        verify(userEventPublisher).publishUpdated(expectedResponse);
    }

    @Test
    void updateUsernameThrowsWhenUserNotFound() {
        UUID userId = UUID.randomUUID();
        UpdateUsernameRequest request = new UpdateUsernameRequest("new_user");

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.updateUsername(userId, request));
        assertTrue(ex.getMessage().contains("error.user.not_found"));
        verify(userRepository, never()).save(any(UserEntity.class));
    }

    @Test
    void updateUsernameThrowsWhenUsernameTaken() {
        UUID userId = UUID.randomUUID();
        UpdateUsernameRequest request = new UpdateUsernameRequest("taken_user");

        UserEntity existingUser = new UserEntity(userId, "user@test.com", "current_user", null, null, null, UserStatus.OFFLINE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(userRepository.findByUsernameIgnoreCase("taken_user")).thenReturn(List.of(mock(UserEntity.class)));

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> userService.updateUsername(userId, request));
        assertTrue(ex.getArgs()[0].equals("taken_user"));
        verify(userRepository, never()).save(any(UserEntity.class));
    }

    @Test
    void updateUsernameSucceedsWhenSameUsername() {
        UUID userId = UUID.randomUUID();
        String username = "same_user";
        UpdateUsernameRequest request = new UpdateUsernameRequest(username);

        UserEntity existingUser = new UserEntity(userId, "user@test.com", username, null, "Test User", null, UserStatus.OFFLINE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(UserEntity.class))).thenReturn(existingUser);

        UserResponse expectedResponse = new UserResponse(
                userId, username, "user@test.com", "Test User",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(UserEntity.class))).thenReturn(expectedResponse);

        UserResponse response = userService.updateUsername(userId, request);

        assertNotNull(response);
        assertEquals(username, response.username());
        verify(userRepository, never()).findByUsernameIgnoreCase(anyString());
    }

    @Test
    void softDeleteUser_success() {
        UUID userId = UUID.randomUUID();

        UserEntity user = new UserEntity(userId, null, "testuser", null, null, null, UserStatus.OFFLINE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(refreshTokenRepository.findByUserIdAndRevokedFalse(userId)).thenReturn(Collections.emptyList());

        userService.softDeleteUser(userId);

        assertTrue(user.isDeleted());
        assertNotNull(user.getDeletedAt());
        verify(userRepository).save(user);
        verify(refreshTokenRepository).findByUserIdAndRevokedFalse(userId);
        verify(userEventPublisher).publishDeleted(userId);
    }

    @Test
    void softDeleteUser_throws404_whenNotFound() {
        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.softDeleteUser(userId));
        assertTrue(ex.getMessage().contains("error.user.not_found"));
        verify(userRepository, never()).save(any());
        verify(refreshTokenRepository, never()).findByUserIdAndRevokedFalse(any());
    }

    @Test
    void createUserEncodesPassword() {
        RegisterRequest request = new RegisterRequest("john_doe", "john@test.com", "password123", "John Doe");

        when(userRepository.findByUsernameIgnoreCase("john_doe")).thenReturn(Collections.emptyList());
        when(userRepository.existsByEmail("john@test.com")).thenReturn(false);

        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse expectedResponse = new UserResponse(
                UUID.randomUUID(), "john_doe", "john@test.com", "John Doe",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toResponse(any(UserEntity.class))).thenReturn(expectedResponse);
        when(jwtService.generateVerificationToken(any())).thenReturn("test-verification-token");
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString());

        userService.createUser(request);

        verify(userRepository).save(argThat(user ->
                user.getPasswordHash() != null &&
                !user.getPasswordHash().equals("password123") &&
                passwordEncoder.matches("password123", user.getPasswordHash()) &&
                "MEMBER".equals(user.getRoleName())
        ));
    }

    @Test
    void changePassword_success() {
        UUID userId = UUID.randomUUID();
        String currentPassword = "oldPass123";
        String newPassword = "newPass456";
        ChangePasswordRequest request = new ChangePasswordRequest(currentPassword, newPassword);

        UserEntity user = new UserEntity(userId, null, null, passwordEncoder.encode(currentPassword), null, null, UserStatus.OFFLINE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        userService.changePassword(userId, request);

        assertTrue(passwordEncoder.matches(newPassword, user.getPasswordHash()));
        verify(userRepository).save(user);
    }

    @Test
    void changePassword_throws_whenCurrentPasswordIncorrect() {
        UUID userId = UUID.randomUUID();
        ChangePasswordRequest request = new ChangePasswordRequest("wrongPassword", "newPass456");

        UserEntity user = new UserEntity(userId, null, null, passwordEncoder.encode("correctPassword"), null, null, UserStatus.OFFLINE);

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

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.changePassword(userId, request));
        assertTrue(ex.getMessage().contains("error.user.not_found"));
        verify(userRepository, never()).save(any());
    }
}
