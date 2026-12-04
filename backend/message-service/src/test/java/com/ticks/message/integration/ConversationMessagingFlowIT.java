package com.ticks.message.integration;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.dto.response.LinkPreviewResponseDto;
import com.ticks.message.service.preview.OpenGraphClient;
import com.ticks.message.dto.response.PinnedMessagesResponseDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import java.time.Duration;
import java.util.ArrayList;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import javax.crypto.SecretKey;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class ConversationMessagingFlowIT {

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

    @MockBean
    private OpenGraphClient openGraphClient;

    @LocalServerPort
    private int port;

    @Value("${application.security.jwt.secret-key}")
    private String jwtSecretKey;

    private static final UUID WORKSPACE_ID = UUID.randomUUID();

    @Test
    void defaultChannelEndpointPersistsOnePublicChannelWithOwnerOnRepeatedRequests() {
        var workspace = UUID.randomUUID();
        var owner = UUID.randomUUID();
        var member = UUID.randomUUID();
        when(workspaceServiceClient.getWorkspaceMemberRole(workspace, owner)).thenReturn("OWNER");
        when(workspaceServiceClient.getWorkspaceMemberRole(workspace, member)).thenReturn("MEMBER");
        var url = "/api/internal/workspaces/" + workspace + "/default-channel";
        assertThat(rest.postForEntity(url, new HttpEntity<>(userHeaders(member)), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        for (int attempt = 0; attempt < 2; attempt++) {
            assertThat(rest.postForEntity(url, new HttpEntity<>(userHeaders(owner)), String.class)
                    .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        }
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM conversations WHERE workspace_id = ? AND name = 'general' AND visibility = 'PUBLIC'",
                Integer.class, workspace)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM conversation_members m JOIN conversations c ON c.id = m.conversation_id "
                        + "WHERE c.workspace_id = ? AND m.user_id = ? AND m.role = 'OWNER'",
                Integer.class, workspace, owner)).isEqualTo(1);
    }

    @Test
    void pinsPersistEnforcePermissionsAndNotifyTheChannelOnce() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID reader = UUID.randomUUID();
        UUID channelId = createChannel(owner, "pin-flow").id();
        var readerHeaders = userHeaders(reader);
        readerHeaders.set(SecurityConstants.WORKSPACE_ID_HEADER, WORKSPACE_ID.toString());
        var join = rest.postForEntity("/api/v1/channels/" + channelId + "/join",
            new HttpEntity<>(readerHeaders), String.class);
        assertThat(join.getStatusCode()).isEqualTo(HttpStatus.OK);
        var message = sendMessage(reader, channelId, "Important release details", null);
        String pinUrl = "/api/v1/messages/" + message.id() + "/pin";
        var forbidden = rest.postForEntity(pinUrl, new HttpEntity<>(userHeaders(reader)), String.class);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        for (int attempt = 0; attempt < 2; attempt++) {
            var pinned = rest.postForEntity(pinUrl, new HttpEntity<>(userHeaders(owner)), MessageResponseDto.class);
            assertThat(pinned.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(pinned.getBody().pinned()).isTrue();
        }
        var listed = rest.exchange("/api/v1/channels/" + channelId + "/pins", HttpMethod.GET,
            new HttpEntity<>(userHeaders(reader)), PinnedMessagesResponseDto.class);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listed.getBody().totalCount()).isEqualTo(1);
        assertThat(listed.getBody().canManage()).isFalse();
        assertThat(listed.getBody().messages()).extracting(MessageResponseDto::id).containsExactly(message.id());
        assertThat(jdbcTemplate.queryForObject("SELECT pinned FROM messages WHERE id = ?", Boolean.class, message.id())).isTrue();

        List<com.fasterxml.jackson.databind.JsonNode> notifications = new ArrayList<>();
        var mapper = new ObjectMapper();
        try (var consumer = new KafkaConsumer<String, String>(Map.of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
            ConsumerConfig.GROUP_ID_CONFIG, "pin-test-" + UUID.randomUUID(),
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class))) {
            consumer.subscribe(List.of("message-events"));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
            while (System.nanoTime() < deadline) {
                for (var record : consumer.poll(Duration.ofMillis(250))) {
                    var event = mapper.readTree(record.value());
                    if ("message.pinned".equals(event.path("eventType").asText())
                        && message.id().toString().equals(event.path("linkId").asText())) notifications.add(event);
                }
            }
        }
        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst().path("recipientUserId").asText()).isEqualTo(reader.toString());
        assertThat(notifications.getFirst().path("actorUserId").asText()).isEqualTo(owner.toString());
        assertThat(notifications.getFirst().path("threadId").asText()).isEqualTo(message.id().toString());

        forbidden = rest.exchange(pinUrl, HttpMethod.DELETE, new HttpEntity<>(userHeaders(reader)), String.class);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        var unpinned = rest.exchange(pinUrl, HttpMethod.DELETE, new HttpEntity<>(userHeaders(owner)), MessageResponseDto.class);
        assertThat(unpinned.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(unpinned.getBody().pinned()).isFalse();
        listed = rest.exchange("/api/v1/channels/" + channelId + "/pins", HttpMethod.GET,
            new HttpEntity<>(userHeaders(owner)), PinnedMessagesResponseDto.class);
        assertThat(listed.getBody().totalCount()).isZero();
    }

    @Test
    void deletedPinnedMessagesAreRemovedFromTheListAndCannotBeRepinned() {
        UUID owner = UUID.randomUUID();
        UUID channelId = createChannel(owner, "pin-deleted").id();
        var message = sendMessage(owner, channelId, "Old announcement", null);
        String pinUrl = "/api/v1/messages/" + message.id() + "/pin";
        var pinned = rest.postForEntity(pinUrl, new HttpEntity<>(userHeaders(owner)), MessageResponseDto.class);
        assertThat(pinned.getStatusCode()).isEqualTo(HttpStatus.OK);
        var deleted = rest.exchange("/api/v1/conversations/" + channelId + "/messages/" + message.id(),
            HttpMethod.DELETE, new HttpEntity<>(userHeaders(owner)), MessageResponseDto.class);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deleted.getBody().pinned()).isFalse();
        var listed = rest.exchange("/api/v1/channels/" + channelId + "/pins", HttpMethod.GET,
            new HttpEntity<>(userHeaders(owner)), PinnedMessagesResponseDto.class);
        assertThat(listed.getBody().totalCount()).isZero();
        var rejected = rest.postForEntity(pinUrl, new HttpEntity<>(userHeaders(owner)), String.class);
        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM messages");
        jdbcTemplate.execute("DELETE FROM conversation_members");
        jdbcTemplate.execute("DELETE FROM conversations");
        when(workspaceServiceClient.getWorkspaceMemberRole(any(), any())).thenReturn("MEMBER");
    }

    @Test
    void linkPreviewsRequireMembershipAndReflectMessageEdits() {
        UUID userId = UUID.randomUUID();
        UUID channelId = createChannel(userId, "preview-channel").id();
        jdbcTemplate.update("UPDATE conversations SET visibility = 'PRIVATE' WHERE id = ?", channelId);
        String url = "https://example.com/" + UUID.randomUUID();
        when(openGraphClient.fetch(url)).thenReturn(java.util.Optional.of(
                new LinkPreviewResponseDto(url, "Shared page", "Description", null)));
        MessageResponseDto message = sendMessage(userId, channelId, url, null);
        String endpoint = "/api/v1/conversations/" + channelId + "/messages/" + message.id() + "/link-previews";
        var response = rest.exchange(endpoint, HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)), LinkPreviewResponseDto[].class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody()[0].title()).isEqualTo("Shared page");
        org.mockito.Mockito.clearInvocations(openGraphClient);
        var denied = rest.exchange(endpoint, HttpMethod.GET,
                new HttpEntity<>(userHeaders(UUID.randomUUID())), String.class);
        assertThat(denied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        org.mockito.Mockito.verifyNoInteractions(openGraphClient);
        var anonymous = rest.getForEntity(endpoint, String.class);
        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        jdbcTemplate.update("UPDATE messages SET content = 'Edited without a link' WHERE id = ?", message.id());
        response = rest.exchange(endpoint, HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)), LinkPreviewResponseDto[].class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    void workspaceSearchCombinesFiltersAndIncludesLastFractionalSecond() {
        UUID userId = UUID.randomUUID();
        UUID channelId = createChannel(userId, "search-primary").id();
        UUID otherChannel = createChannel(userId, "search-other").id();
        UUID outsider = UUID.randomUUID();
        UUID privateChannel = createChannel(outsider, "search-unjoined").id();
        sendMessage(outsider, privateChannel, "search needle hidden", null);
        MessageResponseDto lastSecond = sendMessage(userId, channelId, "search needle", null);
        MessageResponseDto nextDay = sendMessage(userId, channelId, "search needle next day", null);
        MessageResponseDto other = sendMessage(userId, otherChannel, "search needle other", null);
        jdbcTemplate.update("UPDATE messages SET created_at = TIMESTAMP '2026-09-10 23:59:59.999999' WHERE id = ?", lastSecond.id());
        jdbcTemplate.update("UPDATE messages SET created_at = TIMESTAMP '2026-09-11 00:00:00' WHERE id = ?", nextDay.id());
        jdbcTemplate.update("UPDATE messages SET created_at = TIMESTAMP '2026-09-10 12:00:00' WHERE id = ?", other.id());
        HttpHeaders headers = userHeaders(userId);
        headers.set(SecurityConstants.WORKSPACE_ID_HEADER, WORKSPACE_ID.toString());
        String base = "/api/v1/messages/search?q=needle";
        ResponseEntity<com.fasterxml.jackson.databind.JsonNode> response = rest.exchange(
            base + "&channel=" + channelId + "&from=2026-09-10&to=2026-09-10&author=me",
            HttpMethod.GET, new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("totalElements").asInt()).isEqualTo(1);
        assertThat(response.getBody().path("content").get(0).path("id").asText()).isEqualTo(lastSecond.id().toString());

        response = rest.exchange(base + "&from=2026-09-10&to=2026-09-10", HttpMethod.GET,
            new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("totalElements").asInt()).isEqualTo(2);

        response = rest.exchange(base + "&channel=" + channelId, HttpMethod.GET,
            new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("totalElements").asInt()).isEqualTo(2);

        response = rest.exchange(base + "&from=2026-09-11", HttpMethod.GET,
            new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("totalElements").asInt()).isEqualTo(1);

        response = rest.exchange(base + "&to=2026-09-10", HttpMethod.GET,
            new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("totalElements").asInt()).isEqualTo(2);

        response = rest.exchange(base + "&channel=" + privateChannel, HttpMethod.GET,
            new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("totalElements").asInt()).isZero();

        response = rest.exchange(base + "&from=2026-09-11&to=2026-09-10", HttpMethod.GET,
            new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        headers.set(SecurityConstants.WORKSPACE_ID_HEADER, UUID.randomUUID().toString());
        response = rest.exchange(base + "&channel=" + channelId, HttpMethod.GET,
            new HttpEntity<>(headers), com.fasterxml.jackson.databind.JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("totalElements").asInt()).isZero();
    }

    @Test
    void fullChannelMessagingFlow_createChannelSendListReply() {
        UUID userId = UUID.randomUUID();

        UUID channelId = createChannel(userId, "flow-test-channel").id();

        MessageResponseDto parentMessage = sendMessage(userId, channelId, "Hello team", null);
        assertThat(parentMessage.replyCount()).isEqualTo(0L);

        ResponseEntity<MessageResponseDto[]> listResponse = rest.exchange(
                "/api/v1/conversations/" + channelId + "/messages?limit=50",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MessageResponseDto[].class);
        assertThat(listResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listResponse.getBody()).extracting(MessageResponseDto::id).contains(parentMessage.id());

        MessageResponseDto reply = createReply(userId, channelId, parentMessage.id(), "Reply text");
        assertThat(reply.parentId()).isEqualTo(parentMessage.id());

        ResponseEntity<MessageResponseDto[]> repliesResponse = rest.exchange(
                "/api/v1/conversations/" + channelId + "/messages/" + parentMessage.id() + "/replies",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MessageResponseDto[].class);
        assertThat(repliesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(repliesResponse.getBody()).hasSize(1);
        assertThat(repliesResponse.getBody()[0].id()).isEqualTo(reply.id());

        ResponseEntity<MessageResponseDto[]> listAfterReply = rest.exchange(
                "/api/v1/conversations/" + channelId + "/messages?limit=50",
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
                "/api/v1/conversations/" + channelId + "/messages?limit=2",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userId)),
                MessageResponseDto[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
    }

    @Test
    void editMessage_broadcastsUpdateOverWebSocket() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID channelId = createChannel(userId, "edit-ws-test-channel").id();
        MessageResponseDto message = sendMessage(userId, channelId, "Original content", null);

        BlockingQueue<Map<String, Object>> receivedFrames = new LinkedBlockingQueue<>();
        StompSession session = connectStompSession(userId);
        session.subscribe("/topic/conversations/" + channelId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            @SuppressWarnings("unchecked")
            public void handleFrame(StompHeaders headers, Object payload) {
                receivedFrames.add((Map<String, Object>) payload);
            }
        });
        Thread.sleep(300);

        ResponseEntity<MessageResponseDto> editResponse = rest.exchange(
                "/api/v1/conversations/" + channelId + "/messages/" + message.id(),
                HttpMethod.PATCH,
                new HttpEntity<>(new UpdateMessageRequestDto("Edited content"), userHeaders(userId)),
                MessageResponseDto.class);
        assertThat(editResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(editResponse.getBody().edited()).isTrue();

        Map<String, Object> event = receivedFrames.poll(5, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(event.get("type")).isEqualTo("MESSAGE_UPDATED");
        Map<String, Object> eventPayload = (Map<String, Object>) event.get("payload");
        assertThat(eventPayload.get("content")).isEqualTo("Edited content");

        session.disconnect();
    }

    @Test
    void fullDirectMessageFlow_openSendListConversations() {
        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();

        ConversationResponseDto conversation = openDirectConversation(userA, userB);
        assertThat(conversation.id()).isNotNull();

        ConversationResponseDto reopened = openDirectConversation(userA, userB);
        assertThat(reopened.id()).isEqualTo(conversation.id());

        MessageResponseDto message = sendMessage(userA, conversation.id(), "Hey, how are you?", null);
        assertThat(message.userId()).isEqualTo(userA);
        assertThat(message.conversationId()).isEqualTo(conversation.id());

        ResponseEntity<MessageResponseDto[]> messagesResponse = rest.exchange(
                "/api/v1/conversations/" + conversation.id() + "/messages?limit=50",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(userB)),
                MessageResponseDto[].class);
        assertThat(messagesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(messagesResponse.getBody()).extracting(MessageResponseDto::id).contains(message.id());

        HttpHeaders listHeaders = userHeaders(userA);
        listHeaders.set(SecurityConstants.WORKSPACE_ID_HEADER, WORKSPACE_ID.toString());
        ResponseEntity<ConversationResponseDto[]> conversationsResponse = rest.exchange(
                "/api/v1/conversations/direct",
                HttpMethod.GET,
                new HttpEntity<>(listHeaders),
                ConversationResponseDto[].class);
        assertThat(conversationsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(conversationsResponse.getBody()).extracting(ConversationResponseDto::id).contains(conversation.id());
    }

    @Test
    void getMessages_whenUserIsNotParticipant_shouldReturn403() {
        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();

        ConversationResponseDto conversation = openDirectConversation(userA, userB);
        sendMessage(userA, conversation.id(), "private message", null);

        ResponseEntity<String> response = rest.exchange(
                "/api/v1/conversations/" + conversation.id() + "/messages",
                HttpMethod.GET,
                new HttpEntity<>(userHeaders(outsider)),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private StompSession connectStompSession(UUID userId) throws Exception {
        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + buildWebSocketToken(userId));

        return stompClient
                .connectAsync("ws://localhost:" + port + "/ws/messages", new WebSocketHttpHeaders(),
                        connectHeaders, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
    }

    private String buildWebSocketToken(UUID userId) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecretKey));
        Instant now = Instant.now();
        return Jwts.builder()
                .claim("type", "access")
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key)
                .compact();
    }

    private ChannelResponseDto createChannel(UUID creatorId, String name) {
        HttpHeaders headers = userHeaders(creatorId);
        headers.set(SecurityConstants.WORKSPACE_ID_HEADER, WORKSPACE_ID.toString());

        ResponseEntity<ChannelResponseDto> response = rest.postForEntity(
                "/api/v1/channels",
                new HttpEntity<>(new ChannelCreateRequestDto(name, "Description", ChannelVisibilityEnum.PUBLIC), headers),
                ChannelResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private ConversationResponseDto openDirectConversation(UUID requesterId, UUID targetUserId) {
        HttpHeaders headers = userHeaders(requesterId);
        headers.set(SecurityConstants.WORKSPACE_ID_HEADER, WORKSPACE_ID.toString());

        ResponseEntity<ConversationResponseDto> response = rest.exchange(
                "/api/v1/conversations/direct/" + targetUserId,
                HttpMethod.POST,
                new HttpEntity<>(headers),
                ConversationResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private MessageResponseDto sendMessage(UUID userId, UUID conversationId, String content, UUID parentId) {
        ResponseEntity<MessageResponseDto> response = rest.postForEntity(
                "/api/v1/conversations/" + conversationId + "/messages",
                new HttpEntity<>(new CreateMessageRequestDto(content, MessageTypeEnum.TEXT, parentId, null), userHeaders(userId)),
                MessageResponseDto.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private MessageResponseDto createReply(UUID userId, UUID channelId, UUID messageId, String content) {
        ResponseEntity<MessageResponseDto> response = rest.postForEntity(
                "/api/v1/conversations/" + channelId + "/messages/" + messageId + "/replies",
                new HttpEntity<>(new CreateMessageRequestDto(content, MessageTypeEnum.TEXT, null, null), userHeaders(userId)),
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
