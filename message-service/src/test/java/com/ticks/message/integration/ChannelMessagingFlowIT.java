package com.ticks.message.integration;

import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class ChannelMessagingFlowIT {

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

    @MockBean
    private WorkspaceServiceClient workspaceServiceClient;

    private static final UUID WORKSPACE_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM messages");
        jdbcTemplate.execute("DELETE FROM channel_members");
        jdbcTemplate.execute("DELETE FROM channels");
        when(workspaceServiceClient.getWorkspaceMemberRole(any(), any())).thenReturn("MEMBER");
    }

    @Test
    void fullChannelMessagingFlow_createChannelSendListReply() {
        UUID userId = UUID.randomUUID();

        UUID channelId = createChannel(userId, "flow-test-channel").id();

        MessageResponseDto parentMessage = sendMessage(userId, channelId, "Hello team", null);
        assertThat(parentMessage.replyCount()).isEqualTo(0L);

        ResponseEntity<MessageResponseDto[]> listResponse = rest.exchange(
                "/api/v1/channels/" + channelId + "/messages?limit=50",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MessageResponseDto[].class);
        assertThat(listResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listResponse.getBody()).extracting(MessageResponseDto::id).contains(parentMessage.id());

        MessageResponseDto reply = createReply(userId, channelId, parentMessage.id(), "Reply text");
        assertThat(reply.parentId()).isEqualTo(parentMessage.id());

        ResponseEntity<MessageResponseDto[]> repliesResponse = rest.exchange(
                "/api/v1/channels/" + channelId + "/messages/" + parentMessage.id() + "/replies",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MessageResponseDto[].class);
        assertThat(repliesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(repliesResponse.getBody()).hasSize(1);
        assertThat(repliesResponse.getBody()[0].id()).isEqualTo(reply.id());

        ResponseEntity<MessageResponseDto[]> listAfterReply = rest.exchange(
                "/api/v1/channels/" + channelId + "/messages?limit=50",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MessageResponseDto[].class);
        MessageResponseDto parentAfterReply = List.of(listAfterReply.getBody()).stream()
                .filter(m -> m.id().equals(parentMessage.id()))
                .findFirst()
                .orElseThrow();
        assertThat(parentAfterReply.replyCount()).isEqualTo(1L);
    }

    @Test
    void listMessages_respectsPaginationLimit() {
        UUID userId = UUID.randomUUID();
        UUID channelId = createChannel(userId, "pagination-test-channel").id();

        for (int i = 0; i < 5; i++) {
            sendMessage(userId, channelId, "Message " + i, null);
        }

        ResponseEntity<MessageResponseDto[]> response = rest.exchange(
                "/api/v1/channels/" + channelId + "/messages?limit=2",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MessageResponseDto[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
    }

    private ChannelResponseDto createChannel(UUID creatorId, String name) {
        HttpHeaders headers = userHeaders(creatorId);
        headers.set(SecurityConstants.WORKSPACE_ID_HEADER, WORKSPACE_ID.toString());

        ResponseEntity<ChannelResponseDto> response = rest.postForEntity(
                "/api/v1/channels",
                new HttpEntity<>(new ChannelCreateRequestDto(name, "Description", ChannelTypeEnum.PUBLIC), headers),
                ChannelResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private MessageResponseDto sendMessage(UUID userId, UUID channelId, String content, UUID parentId) {
        ResponseEntity<MessageResponseDto> response = rest.postForEntity(
                "/api/v1/channels/" + channelId + "/messages",
                new HttpEntity<>(new CreateMessageRequestDto(content, MessageTypeEnum.TEXT, parentId), userHeaders(userId)),
                MessageResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private MessageResponseDto createReply(UUID userId, UUID channelId, UUID messageId, String content) {
        ResponseEntity<MessageResponseDto> response = rest.postForEntity(
                "/api/v1/channels/" + channelId + "/messages/" + messageId + "/replies",
                new HttpEntity<>(new CreateMessageRequestDto(content, MessageTypeEnum.TEXT, null), userHeaders(userId)),
                MessageResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private HttpHeaders userHeaders(UUID userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(SecurityConstants.USER_ID_HEADER, userId.toString());
        return headers;
    }
}
