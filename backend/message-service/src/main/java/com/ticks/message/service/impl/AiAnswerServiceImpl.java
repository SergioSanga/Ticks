package com.ticks.message.service.impl;

import com.ticks.message.dto.response.AiAnswerResponseDto;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.exception.AiServiceException;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.exception.DownstreamServiceException;
import com.ticks.message.gateway.aiservice.client.GroqAssistantClient;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.AiAnswerService;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.SocketTimeoutException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class AiAnswerServiceImpl implements AiAnswerService {

    private static final int MAX_CONTENT_CHARS = 600;
    private static final String UNKNOWN_AUTHOR = "Miembro";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MessageRepository messageRepository;
    private final GroqAssistantClient groqAssistantClient;

    public AiAnswerServiceImpl(MessageRepository messageRepository, GroqAssistantClient groqAssistantClient) {
        this.messageRepository = messageRepository;
        this.groqAssistantClient = groqAssistantClient;
    }

    @Override
    @Transactional(readOnly = true)
    public AiAnswerResponseDto answer(UUID workspaceId, UUID userId, String question,
                                      List<UUID> messageIds, Map<UUID, String> authors) {
        if (!groqAssistantClient.isConfigured()) {
            log.warn("AI answer requested but Groq is not configured");
            throw new AiServiceException("error.ai.unavailable");
        }
        List<MessageEntity> messages = new ArrayList<>(
            messageRepository.findForAiResults(messageIds, workspaceId, userId));
        messages.removeIf(message -> message.getContent() == null || message.getContent().isBlank());
        if (messages.isEmpty()) {
            throw new BadRequestException("error.ai.answerNoMessages");
        }
        Map<UUID, Integer> positions = new HashMap<>();
        for (int index = 0; index < messageIds.size(); index++) {
            positions.putIfAbsent(messageIds.get(index), index);
        }
        messages.sort(Comparator.comparing(message ->
            positions.getOrDefault(message.getId(), Integer.MAX_VALUE)));

        Map<UUID, String> names = authors == null ? Map.of() : authors;
        List<String> contextLines = new ArrayList<>(messages.size());
        for (int index = 0; index < messages.size(); index++) {
            MessageEntity message = messages.get(index);
            String author = names.getOrDefault(message.getUserId(), UNKNOWN_AUTHOR);
            String date = message.getCreatedAt() == null ? "" : message.getCreatedAt().format(DATE_FORMAT);
            contextLines.add("[" + (index + 1) + "] " + date + " · " + sanitizeAuthor(author) + ": "
                + truncate(message.getContent()));
        }

        String answer = callGroq(question, contextLines);
        return new AiAnswerResponseDto(answer.trim(), messages.stream().map(MessageEntity::getId).toList());
    }

    private String callGroq(String question, List<String> contextLines) {
        try {
            String answer = groqAssistantClient.answer(question, contextLines);
            if (answer == null || answer.isBlank()) {
                log.warn("Groq returned an invalid answer response");
                throw new AiServiceException("error.ai.invalidResponse");
            }
            return answer;
        } catch (AiServiceException exception) {
            throw exception;
        } catch (DownstreamServiceException exception) {
            log.warn("Groq answer downstream error HTTP {}: {}",
                exception.getDownstreamStatus(), exception.getMessage());
            throw new AiServiceException("error.ai.unavailable");
        } catch (FeignException exception) {
            if (isTimeout(exception)) {
                log.warn("Groq answer call timed out");
                throw new AiServiceException("error.ai.timeout");
            }
            log.warn("Groq answer call failed: {}", exception.getMessage());
            throw new AiServiceException("error.ai.unavailable");
        }
    }

    private String sanitizeAuthor(String author) {
        String clean = author == null ? "" : author.replaceAll("[\\r\\n\\[\\]]", " ").trim();
        if (clean.isEmpty()) {
            return UNKNOWN_AUTHOR;
        }
        return clean.length() > 60 ? clean.substring(0, 60) : clean;
    }

    private String truncate(String content) {
        String singleLine = content.replaceAll("\\s+", " ").trim();
        return singleLine.length() > MAX_CONTENT_CHARS
            ? singleLine.substring(0, MAX_CONTENT_CHARS) + "…"
            : singleLine;
    }

    private boolean isTimeout(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof SocketTimeoutException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && message.toLowerCase().contains("timed out")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
