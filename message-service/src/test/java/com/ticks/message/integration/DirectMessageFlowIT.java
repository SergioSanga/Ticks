package com.ticks.message.integration;

import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.dto.response.DmMessageResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class DirectMessageFlowIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test_ticks_message")
            .withUsername("test")
            .withPassword("test");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @Container
    static ConfluentKafkaContainer kafka = new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.0"));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final UUID WORKSPACE_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM dm_messages");
        jdbcTemplate.execute("DELETE FROM direct_messages");
    }

    @Test
    void fullDirectMessageFlow_openSendListConversations() {
        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();

        DirectMessageResponseDto conversation = openConversation(userA, userB);
        assertThat(conversation.id()).isNotNull();

        DirectMessageResponseDto reopened = openConversation(userA, userB);
        assertThat(reopened.id()).isEqualTo(conversation.id());

        DmMessageResponseDto message = sendMessage(userA, conversation.id(), "Hey, how are you?");
        assertThat(message.senderId()).isEqualTo(userA);
        assertThat(message.dmId()).isEqualTo(conversation.id());

        ResponseEntity<DmMessageResponseDto[]> messagesResponse = rest.exchange(
                "/api/v1/direct-messages/" + conversation.id() + "/messages",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userB)),
                DmMessageResponseDto[].class);
        assertThat(messagesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(messagesResponse.getBody()).extracting(DmMessageResponseDto::id).contains(message.id());

        ResponseEntity<DirectMessageResponseDto[]> conversationsResponse = rest.exchange(
                "/api/v1/direct-messages/workspaces/" + WORKSPACE_ID,
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userA)),
                DirectMessageResponseDto[].class);
        assertThat(conversationsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(conversationsResponse.getBody()).extracting(DirectMessageResponseDto::id).contains(conversation.id());
    }

    @Test
    void getMessages_whenUserIsNotParticipant_shouldReturn403() {
        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();

        DirectMessageResponseDto conversation = openConversation(userA, userB);
        sendMessage(userA, conversation.id(), "private message");

        ResponseEntity<String> response = rest.exchange(
                "/api/v1/direct-messages/" + conversation.id() + "/messages",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(outsider)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private DirectMessageResponseDto openConversation(UUID requesterId, UUID targetUserId) {
        ResponseEntity<DirectMessageResponseDto> response = rest.exchange(
                "/api/v1/direct-messages/workspaces/" + WORKSPACE_ID + "/open/" + targetUserId,
                HttpMethod.POST,
                new HttpEntity<>(userHeaders(requesterId)),
                DirectMessageResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private DmMessageResponseDto sendMessage(UUID senderId, UUID dmId, String content) {
        ResponseEntity<DmMessageResponseDto> response = rest.postForEntity(
                "/api/v1/direct-messages/" + dmId + "/messages",
                new HttpEntity<>(new CreateDmMessageRequestDto(content, MessageTypeEnum.TEXT), userHeaders(senderId)),
                DmMessageResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private HttpHeaders userHeaders(UUID userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(SecurityConstants.USER_ID_HEADER, userId.toString());
        return headers;
    }
}
