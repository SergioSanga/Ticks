package com.ticks.message.exception;

import com.ticks.message.dto.response.ApiError;
import com.ticks.message.dto.response.FeignErrorResponse;
import com.ticks.message.i18n.MessageManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static final String LOG_BAD_REQUEST = "Bad request on {}: {}";

    private final MessageManager messageManager;

    public GlobalExceptionHandler(MessageManager messageManager) {
        this.messageManager = messageManager;
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> handleConflict(ConflictException ex, HttpServletRequest request) {
        log.warn("Conflict on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.CONFLICT.value(),
                messageManager.getMessage("error.summary.conflict"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(
            ForbiddenException ex,
            HttpServletRequest request
    ) {

        log.warn("Forbidden request on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.FORBIDDEN.value(),
                messageManager.getMessage("error.summary.forbidden"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(
            NotFoundException ex,
            HttpServletRequest request
    ) {

        log.warn("Not found on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                messageManager.getMessage("error.summary.notFound"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                request.getRequestURI()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> handleBadRequest(
            BadRequestException ex,
            HttpServletRequest request
    ) {

        log.warn(LOG_BAD_REQUEST, request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage("error.summary.invalidParams"),
                messageManager.getMessage(ex.getCode(), ex.getArgs()),
                request.getRequestURI()
        );
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(AiServiceException.class)
    public ResponseEntity<ApiError> handleAiService(
            AiServiceException ex,
            HttpServletRequest request
    ) {
        log.warn("AI service error on {}: {}", request.getRequestURI(), ex.getCode());
        ApiError error = new ApiError(
                HttpStatus.BAD_GATEWAY.value(),
                messageManager.getMessage("error.summary.badGateway"),
                messageManager.getMessage(ex.getCode()),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationErrors(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        FieldError fieldError = ex.getBindingResult().getFieldErrors().getFirst();
        String field = fieldError.getField();
        String errorMessage = fieldError.getDefaultMessage();
        String message = messageManager.getMessage("validation.error.pattern", field, errorMessage);
        log.warn("Validation failed on {}: {}", request.getRequestURI(), message);
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage("error.summary.invalidParams"),
                message,
                request.getRequestURI()
        );
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        log.warn(LOG_BAD_REQUEST, request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage("error.summary.invalidParams"),
                messageManager.getMessage("error.typeMismatch.invalidFormat", ex.getName()),
                request.getRequestURI()
        );
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        log.warn("Constraint violation on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage("error.summary.invalidParams"),
                messageManager.getMessage("validation.message.search.query_too_short"),
                request.getRequestURI()
        );
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleHandlerMethodValidation(
            HandlerMethodValidationException ex,
            HttpServletRequest request
    ) {
        log.warn("Handler method validation failed on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage("error.summary.invalidParams"),
                messageManager.getMessage("validation.message.search.query_too_short"),
                request.getRequestURI()
        );
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler({
            MissingRequestHeaderException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<ApiError> handleBadRequest(
            Exception ex,
            HttpServletRequest request
    ) {
        log.warn(LOG_BAD_REQUEST, request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage("error.summary.invalidParams"),
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthenticationException(
            AuthenticationException ex, HttpServletRequest request) {
        log.warn("Authentication failed on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.UNAUTHORIZED.value(),
                messageManager.getMessage("error.summary.unauthorized"),
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDeniedException(
            AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.FORBIDDEN.value(),
                messageManager.getMessage("error.summary.forbidden"),
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgumentException(
            IllegalArgumentException ex, HttpServletRequest request) {
        log.warn("Illegal argument on {}: {}", request.getRequestURI(), ex.getMessage());
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage("error.summary.invalidParams"),
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(DownstreamServiceException.class)
    public ResponseEntity<FeignErrorResponse> handleDownstreamService(
            DownstreamServiceException ex, HttpServletRequest request) {

        log.warn("Downstream {} error on {}: {}",
                ex.getServiceName(), request.getRequestURI(), ex.getMessage());

        HttpStatus httpStatus = mapDownstreamStatus(ex.getDownstreamStatus());

        FeignErrorResponse response = new FeignErrorResponse(
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                ex.getMessage(),
                ex.getServiceName(),
                ex.getDownstreamStatus(),
                ex.getDownstreamPath(),
                request.getRequestURI(),
                java.time.LocalDateTime.now()
        );

        return ResponseEntity.status(httpStatus).body(response);
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ApiError> handleFeignException(
            FeignException ex, HttpServletRequest request) {
        log.warn("Downstream service call failed on {}: {}", request.getRequestURI(), ex.getMessage());

        String serviceName = extractServiceName(ex);
        String message = messageManager.getMessage("error.downstream.unavailable", serviceName);

        ApiError error = new ApiError(
                HttpStatus.BAD_GATEWAY.value(),
                messageManager.getMessage("error.summary.badGateway"),
                message,
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
    }

    private String extractServiceName(FeignException ex) {
        String message = ex.getMessage();
        if (message == null) return "downstream service";

        String[] methods = {"GET", "POST", "PUT", "PATCH", "DELETE"};
        for (String method : methods) {
            String marker = method + " http";
            int idx = message.indexOf(marker);
            if (idx != -1) {
                String afterMethod = message.substring(idx + method.length() + 1);
                int end = afterMethod.indexOf(' ');
                if (end != -1) afterMethod = afterMethod.substring(0, end);
                if (afterMethod.contains("://")) {
                    String host = afterMethod.substring(afterMethod.indexOf("://") + 3);
                    int pathStart = host.indexOf('/');
                    if (pathStart != -1) host = host.substring(0, pathStart);
                    return host;
                }
            }
        }
        return "downstream service";
    }

    private HttpStatus mapDownstreamStatus(int downstreamStatus) {
        return switch (downstreamStatus) {
            case 400 -> HttpStatus.BAD_REQUEST;
            case 401 -> HttpStatus.UNAUTHORIZED;
            case 403 -> HttpStatus.FORBIDDEN;
            case 404 -> HttpStatus.NOT_FOUND;
            case 409 -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_GATEWAY;
        };
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleException(
            Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        ApiError error = new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                messageManager.getMessage("error.summary.internalServer"),
                ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
