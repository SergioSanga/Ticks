package com.ticks.auth.integration;

import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.UserEventPublisher;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class AuthServiceIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test_ticks_auth")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
    }

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private JavaMailSender mailSender;

    @MockBean
    private UserEventPublisher userEventPublisher;

    private static final String TEST_USERNAME = "integration_test";
    private static final String TEST_EMAIL = "integration@test.com";
    private static final String TEST_PASSWORD = "TestPass123!";
    private static final String TEST_NAME = "Integration Test";

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM login_attempts");
        jdbcTemplate.execute("DELETE FROM refresh_tokens");
        jdbcTemplate.execute("DELETE FROM password_reset_tokens");
        jdbcTemplate.execute("DELETE FROM users");
    }

    @Test
    void registerUser_shouldReturn201() {
        var request = new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME);

        ResponseEntity<UserResponse> response = rest.postForEntity(
                "/auth/register", request, UserResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().username()).isEqualTo(TEST_USERNAME);
        assertThat(response.getBody().email()).isEqualTo(TEST_EMAIL);
        assertThat(response.getBody().name()).isEqualTo(TEST_NAME);
        assertThat(response.getBody().id()).isNotNull();
    }

    @Test
    void registerUser_whenDuplicateEmail_shouldReturn409() {
        rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);

        ResponseEntity<Map> response = rest.postForEntity("/auth/register",
                new RegisterRequest("other_user", TEST_EMAIL, TEST_PASSWORD, "Other User"),
                Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void registerUser_whenDuplicateUsername_shouldReturn409() {
        rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);

        ResponseEntity<Map> response = rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, "other@test.com", TEST_PASSWORD, "Other User"),
                Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void registerUser_whenInvalidInput_shouldReturn400() {
        var request = new RegisterRequest("ab", "invalid", "short", "");

        ResponseEntity<Map> response = rest.postForEntity(
                "/auth/register", request, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void login_afterRegister_shouldReturnTokens() {
        registerVerifiedUser();

        ResponseEntity<AuthResponse> response = rest.postForEntity(
                "/auth/login",
                new LoginRequest(TEST_EMAIL, TEST_PASSWORD),
                AuthResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accessToken()).isNotBlank();
        assertThat(response.getBody().refreshToken()).isNotBlank();
        assertThat(response.getBody().userId()).isNotNull();
        assertThat(response.getBody().email()).isEqualTo(TEST_EMAIL);
        assertThat(response.getBody().username()).isEqualTo(TEST_USERNAME);
    }

    @Test
    void login_withInvalidCredentials_shouldReturn401() {
        ResponseEntity<Map> response = rest.postForEntity(
                "/auth/login",
                new LoginRequest("nonexistent@test.com", "WrongPass1!"),
                Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refreshToken_afterLogin_shouldReturnNewTokens() {
        registerVerifiedUser();

        AuthResponse login = rest.postForEntity(
                "/auth/login",
                new LoginRequest(TEST_EMAIL, TEST_PASSWORD),
                AuthResponse.class).getBody();

        ResponseEntity<AuthResponse> refreshResponse = rest.postForEntity(
                "/auth/refresh",
                Map.of("refreshToken", login.refreshToken()),
                AuthResponse.class);

        assertThat(refreshResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(refreshResponse.getBody()).isNotNull();
        assertThat(refreshResponse.getBody().accessToken()).isNotBlank();
        assertThat(refreshResponse.getBody().refreshToken()).isNotBlank();
        assertThat(refreshResponse.getBody().refreshToken()).isNotEqualTo(login.refreshToken());
    }

    @Test
    void logout_afterLogin_shouldInvalidateToken() {
        registerVerifiedUser();

        AuthResponse login = rest.postForEntity(
                "/auth/login",
                new LoginRequest(TEST_EMAIL, TEST_PASSWORD),
                AuthResponse.class).getBody();

        ResponseEntity<Void> logoutResponse = rest.exchange(
                "/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("refreshToken", login.refreshToken())),
                Void.class);

        assertThat(logoutResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void userProfile_withUserIdHeader_shouldReturnProfile() {
        registerVerifiedUser();

        AuthResponse login = rest.postForEntity(
                "/auth/login",
                new LoginRequest(TEST_EMAIL, TEST_PASSWORD),
                AuthResponse.class).getBody();

        var headers = new org.springframework.http.HttpHeaders();
        headers.set("X-User-Id", login.userId().toString());

        ResponseEntity<UserResponse> profileResponse = rest.exchange(
                "/users/me",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                UserResponse.class);

        assertThat(profileResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(profileResponse.getBody()).isNotNull();
        assertThat(profileResponse.getBody().email()).isEqualTo(TEST_EMAIL);
        assertThat(profileResponse.getBody().username()).isEqualTo(TEST_USERNAME);
    }

    @Test
    void checkUsername_shouldReturnAvailability() {
        rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);

        ResponseEntity<Map> available = rest.getForEntity(
                "/users/check-username?username=available_user", Map.class);

        assertThat(available.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(available.getBody()).isNotNull();
        assertThat(available.getBody().get("available")).isEqualTo(true);

        ResponseEntity<Map> taken = rest.getForEntity(
                "/users/check-username?username=" + TEST_USERNAME, Map.class);

        assertThat(taken.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(taken.getBody()).isNotNull();
        assertThat(taken.getBody().get("available")).isEqualTo(false);
    }

    @Test
    void forgotPassword_whenSmtpFails_shouldReturn503_andKeepChallenge() {
        registerVerifiedUser();
        doThrow(new MailSendException("smtp down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        ResponseEntity<Map> response = rest.postForEntity(
                "/auth/forgot-password", new ForgotPasswordRequest(TEST_EMAIL), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        Integer pendingTokens = jdbcTemplate.queryForObject(
                "select count(*) from password_reset_tokens pt "
                        + "join users u on u.id = pt.user_id where u.email = ?",
                Integer.class, TEST_EMAIL);
        assertThat(pendingTokens).as("reset challenge persists after mail failure").isPositive();
    }

    @Test
    void register_whenSmtpFails_shouldReturn503_andNotCreateUser() {
        doThrow(new MailSendException("smtp down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        ResponseEntity<Map> response = rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(userRepository.findByEmail(TEST_EMAIL)).isEmpty();
    }

    private void registerVerifiedUser() {
        var registration = rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME), UserResponse.class);
        assertThat(registration.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mail.capture());
        var token = Pattern.compile("token=([A-Za-z0-9._-]+)").matcher(mail.getValue().getText());
        assertThat(token.find()).as("Registration email contains a verification token").isTrue();
        var verification = rest.postForEntity("/auth/verify-email", Map.of("token", token.group(1)), Void.class);
        assertThat(verification.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
