package com.ticks.auth.service;

import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.repository.UserRepository;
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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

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

    private static final String TEST_USERNAME = "integration_test";
    private static final String TEST_EMAIL = "integration@test.com";
    private static final String TEST_PASSWORD = "TestPass123!";
    private static final String TEST_NAME = "Integration Test";

    @BeforeEach
    void setUp() {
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
        rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);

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
        rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);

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
        rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);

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
        rest.postForEntity("/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);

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

    private org.springframework.http.HttpHeaders createAuthHeaders(String token) {
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
