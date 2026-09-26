package com.ticks.auth.integration;

import com.ticks.auth.dto.request.MfaEnableRequest;
import com.ticks.auth.dto.request.MfaSendCodeRequest;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.clearInvocations;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class MfaFlowIT {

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

    private static final Pattern CODE_PATTERN = Pattern.compile("code is: (\\d{6})");

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private JavaMailSender mailSender;

    @MockBean
    private UserEventPublisher userEventPublisher;

    private static final String TEST_USERNAME = "mfa_flow_test";
    private static final String TEST_EMAIL = "mfa_flow@test.com";
    private static final String TEST_PASSWORD = "TestPass123!";
    private static final String TEST_NAME = "MFA Flow Test";

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM mfa_challenges");
        jdbcTemplate.execute("DELETE FROM mfa_settings");
        jdbcTemplate.execute("DELETE FROM users");
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void fullMfaFlow_enableSendVerifyDisable() {
        UUID userId = registerUser();

        ResponseEntity<MfaStatusResponse> enableResponse = rest.exchange(
                "/auth/mfa/enable",
                HttpMethod.POST,
                new HttpEntity<>(new MfaEnableRequest(), userHeaders(userId)),
                MfaStatusResponse.class);
        assertThat(enableResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(enableResponse.getBody()).isNotNull();
        assertThat(enableResponse.getBody().enabled()).isTrue();
        assertThat(enableResponse.getBody().email()).isEqualTo(TEST_EMAIL);

        ResponseEntity<MfaStatusResponse> statusAfterEnable = rest.exchange(
                "/auth/mfa/status",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MfaStatusResponse.class);
        assertThat(statusAfterEnable.getBody()).isNotNull();
        assertThat(statusAfterEnable.getBody().enabled()).isTrue();

        ResponseEntity<MfaSendCodeResponse> sendCodeResponse = rest.postForEntity(
                "/auth/mfa/send-code",
                new HttpEntity<>(new MfaSendCodeRequest(userId.toString()), userHeaders(userId)),
                MfaSendCodeResponse.class);
        assertThat(sendCodeResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(sendCodeResponse.getBody()).isNotNull();
        String challengeToken = sendCodeResponse.getBody().challengeToken();
        assertThat(challengeToken).isNotBlank();

        String code = extractSentCode();

        ResponseEntity<MfaVerifyResponse> verifyResponse = rest.postForEntity(
                "/auth/mfa/verify",
                new MfaVerifyRequest(challengeToken, code),
                MfaVerifyResponse.class);
        assertThat(verifyResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(verifyResponse.getBody()).isNotNull();
        assertThat(verifyResponse.getBody().valid()).isTrue();
        assertThat(verifyResponse.getBody().userId()).isEqualTo(userId.toString());

        ResponseEntity<Void> disableResponse = rest.exchange(
                "/auth/mfa/disable",
                HttpMethod.POST,
                new HttpEntity<>(userHeaders(userId)),
                Void.class);
        assertThat(disableResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<MfaStatusResponse> statusAfterDisable = rest.exchange(
                "/auth/mfa/status",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MfaStatusResponse.class);
        assertThat(statusAfterDisable.getBody()).isNotNull();
        assertThat(statusAfterDisable.getBody().enabled()).isFalse();
    }

    @Test
    void verify_withWrongCode_shouldReturn401() {
        UUID userId = registerUser();

        rest.exchange(
                "/auth/mfa/enable",
                HttpMethod.POST,
                new HttpEntity<>(new MfaEnableRequest(), userHeaders(userId)),
                MfaStatusResponse.class);

        ResponseEntity<MfaSendCodeResponse> sendCodeResponse = rest.postForEntity(
                "/auth/mfa/send-code",
                new HttpEntity<>(new MfaSendCodeRequest(userId.toString()), userHeaders(userId)),
                MfaSendCodeResponse.class);
        assertThat(sendCodeResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        String challengeToken = sendCodeResponse.getBody().challengeToken();
        String wrongCode = extractSentCode().equals("000000") ? "000001" : "000000";

        ResponseEntity<MfaVerifyResponse> verifyResponse = rest.postForEntity(
                "/auth/mfa/verify",
                new MfaVerifyRequest(challengeToken, wrongCode),
                MfaVerifyResponse.class);

        assertThat(verifyResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(verifyResponse.getBody()).isNotNull();
        assertThat(verifyResponse.getBody().valid()).isFalse();
    }

    @Test
    void sendCode_whenSmtpFails_returns503_andDoesNotBlockRetry() {
        UUID userId = registerUser();
        rest.exchange(
                "/auth/mfa/enable",
                HttpMethod.POST,
                new HttpEntity<>(new MfaEnableRequest(), userHeaders(userId)),
                MfaStatusResponse.class);

        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));
        ResponseEntity<Map> failed = rest.postForEntity(
                "/auth/mfa/send-code",
                new HttpEntity<>(new MfaSendCodeRequest(userId.toString()), userHeaders(userId)),
                Map.class);
        assertThat(failed.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        Integer challenges = jdbcTemplate.queryForObject(
                "select count(*) from mfa_challenges where user_id = ?", Integer.class, userId);
        assertThat(challenges).as("failed send must not leave a challenge behind").isZero();

        doNothing().when(mailSender).send(any(SimpleMailMessage.class));
        ResponseEntity<MfaSendCodeResponse> retry = rest.postForEntity(
                "/auth/mfa/send-code",
                new HttpEntity<>(new MfaSendCodeRequest(userId.toString()), userHeaders(userId)),
                MfaSendCodeResponse.class);
        assertThat(retry.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(retry.getBody()).isNotNull();
        assertThat(retry.getBody().challengeToken()).isNotBlank();
    }

    private UUID registerUser() {
        ResponseEntity<UserResponse> response = rest.postForEntity(
                "/auth/register",
                new RegisterRequest(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_NAME),
                UserResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        clearInvocations(mailSender);
        return response.getBody().id();
    }

    private String extractSentCode() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        String body = captor.getValue().getText();
        Matcher matcher = CODE_PATTERN.matcher(body);
        assertThat(matcher.find()).as("MFA code found in email body: %s", body).isTrue();
        return matcher.group(1);
    }

    private HttpHeaders userHeaders(UUID userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        return headers;
    }
}
