package com.ticks.auth.integration;

import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.EmailService;
import com.ticks.auth.service.UserEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class EmailRoutingIT {

    @Autowired private TestRestTemplate rest;
    @Autowired private UserRepository userRepository;

    @MockBean private EmailService emailService;
    @MockBean private UserEventPublisher userEventPublisher;

    private static final String PASSWORD = "TestPass123!";

    @BeforeEach
    void cleanUp() {
        userRepository.deleteAll();
        clearInvocations(emailService);
    }

    @Test
    void register_storesNormalizedEmail() {
        ResponseEntity<UserResponse> response = rest.postForEntity("/auth/register",
                new RegisterRequest("routing_user", "Profa@Example.COM", PASSWORD, "Profa"),
                UserResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().email()).isEqualTo("profa@example.com");
    }

    @Test
    void register_twiceWithDifferentCase_isDuplicate() {
        rest.postForEntity("/auth/register",
                new RegisterRequest("routing_user", "profa@example.com", PASSWORD, "Profa"),
                UserResponse.class);

        ResponseEntity<?> duplicate = rest.postForEntity("/auth/register",
                new RegisterRequest("routing_other", "PROFA@EXAMPLE.com", PASSWORD, "Profa"),
                Object.class);

        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void forgotPassword_withDifferentCase_sendsToRegisteredAddress() {
        saveUser("RoutingCase", "Profa@Example.com");

        ResponseEntity<ResetChallengeResponse> response = rest.postForEntity(
                "/auth/forgot-password",
                new ForgotPasswordRequest("PROFA@example.com"),
                ResetChallengeResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().challengeToken()).isNotBlank();
        verify(emailService).sendPasswordResetEmail(eq("Profa@Example.com"), anyString());
    }

    @Test
    void forgotPassword_forUnknownAddress_sendsNothing() {
        ResponseEntity<ResetChallengeResponse> response = rest.postForEntity(
                "/auth/forgot-password",
                new ForgotPasswordRequest("nobody@nowhere.invalid"),
                ResetChallengeResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
    }

    private void saveUser(String username, String email) {
        UserEntity user = new UserEntity(null, email, username, "{noop}", "Profa", null,
                com.ticks.auth.enums.UserStatus.OFFLINE);
        user.markEmailVerified();
        userRepository.save(user);
    }
}
