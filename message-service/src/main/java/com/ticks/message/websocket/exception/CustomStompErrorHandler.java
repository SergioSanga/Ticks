package com.ticks.message.websocket.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.dto.response.ApiError;
import com.ticks.message.exception.LocalizedException;
import com.ticks.message.i18n.MessageManager;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.util.JsonUtils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.StompSubProtocolErrorHandler;

import java.security.Principal;

@Slf4j
@Component
public class CustomStompErrorHandler extends StompSubProtocolErrorHandler {

    private final ObjectMapper objectMapper;
    private final MessageManager messageManager;
    private final SimpMessagingTemplate messagingTemplate;

    public CustomStompErrorHandler(
            ObjectMapper objectMapper,
            MessageManager messageManager,
            @Lazy SimpMessagingTemplate messagingTemplate
    ) {
        this.objectMapper = objectMapper;
        this.messageManager = messageManager;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public Message<byte[]> handleClientMessageProcessingError(
            Message<byte[]> clientMessage, Throwable ex) {

        Throwable cause = resolveWebSocketException(ex);

        if (!isWebSocketException(cause)) {
            return super.handleClientMessageProcessingError(clientMessage, ex);
        }

        String path = getPath(clientMessage);
        ApiError error = buildApiError(cause, path);

        StompHeaderAccessor clientAccessor = StompHeaderAccessor.wrap(clientMessage);

        if (StompCommand.CONNECT.equals(clientAccessor.getCommand())) {
            return buildErrorFrame(error);
        }

        Principal principal = clientAccessor.getUser();
        sendToUserQueue(error, principal);
        return null;
    }

    private ApiError buildApiError(Throwable cause, String path) {
        int status = getHttpStatus(cause);
        String summary = messageManager.getMessage(getSummaryKey(cause));
        String detail = cause instanceof LocalizedException localized
                ? messageManager.getMessage(localized.getCode(), localized.getArgs())
                : cause.getMessage();
        return new ApiError(status, summary, detail, path);
    }

    private void sendToUserQueue(ApiError error, Principal principal) {
        if (principal != null) {
            messagingTemplate.convertAndSendToUser(principal.getName(), WebSocketRoutes.WS_ERRORS, error);
        } else {
            log.warn("No principal available to deliver WebSocket error to user queue");
        }
    }

    private Message<byte[]> buildErrorFrame(ApiError error) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.ERROR);
        accessor.setMessage(error.message());
        byte[] body = JsonUtils.writeAsBytes(objectMapper, error);
        return MessageBuilder.createMessage(body, accessor.getMessageHeaders());
    }

    private static boolean isWebSocketException(Throwable cause) {
        return cause instanceof WebSocketAuthenticationException
                || cause instanceof WebSocketBadRequestException
                || cause instanceof WebSocketNotFoundException
                || cause instanceof WebSocketForbiddenException
                || cause instanceof WebSocketConflictException;
    }

    private static Throwable resolveWebSocketException(Throwable ex) {
        if (isWebSocketException(ex)) {
            return ex;
        }
        Throwable cause = ex.getCause();
        if (cause != null && cause != ex) {
            return resolveWebSocketException(cause);
        }
        return ex;
    }

    private static int getHttpStatus(Throwable cause) {
        if (cause instanceof WebSocketAuthenticationException) return HttpServletResponse.SC_UNAUTHORIZED;
        if (cause instanceof WebSocketBadRequestException) return HttpServletResponse.SC_BAD_REQUEST;
        if (cause instanceof WebSocketNotFoundException) return HttpServletResponse.SC_NOT_FOUND;
        if (cause instanceof WebSocketForbiddenException) return HttpServletResponse.SC_FORBIDDEN;
        if (cause instanceof WebSocketConflictException) return HttpServletResponse.SC_CONFLICT;
        return HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
    }

    private static String getSummaryKey(Throwable cause) {
        if (cause instanceof WebSocketAuthenticationException) return "error.summary.unauthorized";
        if (cause instanceof WebSocketBadRequestException) return "error.summary.invalidParams";
        if (cause instanceof WebSocketNotFoundException) return "error.summary.notFound";
        if (cause instanceof WebSocketForbiddenException) return "error.summary.forbidden";
        if (cause instanceof WebSocketConflictException) return "error.summary.conflict";
        return "error.summary.internalServer";
    }

    private static String getPath(Message<byte[]> clientMessage) {
        if (clientMessage == null) return WebSocketRoutes.WS;
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(clientMessage);
        String destination = accessor.getDestination();
        return destination != null ? destination : WebSocketRoutes.WS;
    }
}
