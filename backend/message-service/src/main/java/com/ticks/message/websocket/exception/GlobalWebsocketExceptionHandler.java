package com.ticks.message.websocket.exception;

import com.ticks.message.dto.response.ApiError;
import com.ticks.message.i18n.MessageManager;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.ControllerAdvice;

import java.security.Principal;

@Slf4j
@ControllerAdvice
public class GlobalWebsocketExceptionHandler {

    private final SimpMessagingTemplate messagingTemplate;
    private final MessageManager messageManager;

    public GlobalWebsocketExceptionHandler(
            SimpMessagingTemplate messagingTemplate,
            MessageManager messageManager
    ) {
        this.messagingTemplate = messagingTemplate;
        this.messageManager = messageManager;
    }

    @MessageExceptionHandler(WebSocketConflictException.class)
    public void handleConflict(WebSocketConflictException ex, Principal principal) {
        log.warn("WebSocket conflict for user {}: {}", principal.getName(), ex.getMessage());
        ApiError error = new ApiError(
                HttpServletResponse.SC_CONFLICT,
                messageManager.getMessage("error.summary.conflict"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                WebSocketRoutes.WS
        );
        messagingTemplate.convertAndSendToUser(principal.getName(), WebSocketRoutes.WS_ERRORS, error);
    }

    @MessageExceptionHandler(WebSocketForbiddenException.class)
    public void handleForbidden(WebSocketForbiddenException ex, Principal principal) {
        log.warn("WebSocket forbidden for user {}: {}", principal.getName(), ex.getMessage());
        ApiError error = new ApiError(
                HttpServletResponse.SC_FORBIDDEN,
                messageManager.getMessage("error.summary.forbidden"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                WebSocketRoutes.WS
        );
        messagingTemplate.convertAndSendToUser(principal.getName(), WebSocketRoutes.WS_ERRORS, error);
    }

    @MessageExceptionHandler(WebSocketNotFoundException.class)
    public void handleNotFound(WebSocketNotFoundException ex, Principal principal) {
        log.warn("WebSocket not found for user {}: {}", principal.getName(), ex.getMessage());
        ApiError error = new ApiError(
                HttpServletResponse.SC_NOT_FOUND,
                messageManager.getMessage("error.summary.notFound"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                WebSocketRoutes.WS
        );
        messagingTemplate.convertAndSendToUser(principal.getName(), WebSocketRoutes.WS_ERRORS, error);
    }

    @MessageExceptionHandler(WebSocketBadRequestException.class)
    public void handleBadRequest(WebSocketBadRequestException ex, Principal principal) {
        log.warn("WebSocket bad request for user {}: {}", principal.getName(), ex.getMessage());
        ApiError error = new ApiError(
                HttpServletResponse.SC_BAD_REQUEST,
                messageManager.getMessage("error.summary.invalidParams"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                WebSocketRoutes.WS
        );
        messagingTemplate.convertAndSendToUser(principal.getName(), WebSocketRoutes.WS_ERRORS, error);
    }

    @MessageExceptionHandler(WebSocketAuthenticationException.class)
    public void handleWebSocketAuthentication(
            WebSocketAuthenticationException ex, Principal principal) {
        log.warn("WebSocket authentication for user {}: {}", principal.getName(), ex.getMessage());
        ApiError error = new ApiError(
                HttpServletResponse.SC_UNAUTHORIZED,
                messageManager.getMessage("error.summary.unauthorized"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                WebSocketRoutes.WS
        );
        messagingTemplate.convertAndSendToUser(principal.getName(), WebSocketRoutes.WS_ERRORS, error);
    }

    @MessageExceptionHandler(Exception.class)
    public void handleException(Exception ex, Principal principal) {
        log.error("WebSocket controller error for user {}: {}", principal.getName(), ex.getMessage(), ex);
        ApiError error = new ApiError(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                messageManager.getMessage("error.summary.internalServer"),
                ex.getMessage(),
                WebSocketRoutes.WS
        );
        messagingTemplate.convertAndSendToUser(principal.getName(), WebSocketRoutes.WS_ERRORS, error);
    }
}
