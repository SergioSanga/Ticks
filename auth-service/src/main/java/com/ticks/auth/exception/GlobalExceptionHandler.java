package com.ticks.auth.exception;

import com.ticks.auth.dto.response.ApiError;
import com.ticks.auth.i18n.MessageManager;
import com.ticks.auth.util.LogSanitizer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final MessageManager messageManager;

    public GlobalExceptionHandler(MessageManager messageManager) {
        this.messageManager = messageManager;
    }

    @ExceptionHandler(MfaException.class)
    public ResponseEntity<ApiError> handleMfa(MfaException ex, HttpServletRequest request) {
        log.warn("MFA error: {}", ex.getCode(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.mfa", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(EmailException.class)
    public ResponseEntity<ApiError> handleEmail(EmailException ex, HttpServletRequest request) {
        log.error("Email error: {}", ex.getCode(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "error.title.email", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        FieldError fieldError = ex.getBindingResult().getFieldErrors().getFirst();
        log.warn("Validation error on field {}", fieldError.getField());
        String detail = fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : msg("error.validation.invalid", null);
        String message = msg("error.validation.field", new Object[]{fieldError.getField(), detail});
        return buildRaw(HttpStatus.BAD_REQUEST, msg("error.title.validation", null), message, request);
    }

    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<ApiError> handleAccountLocked(AccountLockedException ex, HttpServletRequest request) {
        log.warn("Account locked: {}", ex.getCode(), ex);
        return build(HttpStatus.LOCKED, "error.title.locked", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiError> handleDisabled(DisabledException ex, HttpServletRequest request) {
        log.warn("Account disabled: {}", ex.getMessage());
        return build(HttpStatus.UNAUTHORIZED, "error.title.auth", "error.email.not_verified", null, request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        log.warn("Bad credentials", ex);
        return build(HttpStatus.UNAUTHORIZED, "error.title.auth", "error.auth.invalid_credentials", null, request);
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ApiError> handleUsernameNotFound(UsernameNotFoundException ex, HttpServletRequest request) {
        log.warn("Username not found", ex);
        return build(HttpStatus.UNAUTHORIZED, "error.title.auth", "error.auth.invalid_credentials", null, request);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiError> handleInvalidToken(InvalidTokenException ex, HttpServletRequest request) {
        log.warn("Invalid token: {}", ex.getCode(), ex);
        return build(HttpStatus.UNAUTHORIZED, "error.title.invalid_token", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(VerificationRateLimitException.class)
    public ResponseEntity<ApiError> handleVerificationRateLimit(
            VerificationRateLimitException ex,
            HttpServletRequest request) {
        log.warn("Verification rate limit: {}", ex.getCode());
        return build(HttpStatus.TOO_MANY_REQUESTS, "error.title.rate_limit", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> handleDuplicate(DuplicateResourceException ex, HttpServletRequest request) {
        log.warn("Duplicate resource: {}", ex.getCode(), ex);
        return build(HttpStatus.CONFLICT, "error.title.conflict", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ApiError> handleInvalidPassword(InvalidPasswordException ex, HttpServletRequest request) {
        log.warn("Invalid password: {}", ex.getCode(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.invalid_password", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(UserAlreadyDeletedException.class)
    public ResponseEntity<ApiError> handleAlreadyDeleted(UserAlreadyDeletedException ex, HttpServletRequest request) {
        log.warn("User already deleted: {}", ex.getCode(), ex);
        return build(HttpStatus.CONFLICT, "error.title.conflict", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleBadArgument(IllegalArgumentException ex, HttpServletRequest request) {
        log.warn("Bad argument: {}", LogSanitizer.sanitize(ex.getMessage()));
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", ex.getMessage(), null, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied", ex);
        return build(HttpStatus.FORBIDDEN, "error.title.forbidden", "error.access.denied", null, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        log.warn("Type mismatch: {}", ex.getName(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", "error.param.invalid", new Object[]{ex.getName()}, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleHandlerMethodValidation(HandlerMethodValidationException ex, HttpServletRequest request) {
        int violations = ex.getAllValidationResults().stream()
                .mapToInt(r -> r.getResolvableErrors().size())
                .sum();
        log.warn("Handler validation error with {} violations", violations);
        String details = ex.getAllValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream())
                .map(e -> e.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse(msg("error.validation.invalid", null));
        return buildRaw(HttpStatus.BAD_REQUEST, msg("error.title.validation", null), details, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        log.warn("Missing parameter: {}", ex.getParameterName(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", "error.param.missing", new Object[]{ex.getParameterName()}, request);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        log.warn("Not found: {}", ex.getCode(), ex);
        return build(HttpStatus.NOT_FOUND, "error.title.not_found", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(ProcessErrorException.class)
    public ResponseEntity<ApiError> handleProcessError(ProcessErrorException ex, HttpServletRequest request) {
        log.warn("Process error: {}", ex.getCode(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(CommandException.class)
    public ResponseEntity<ApiError> handleCommandError(CommandException ex, HttpServletRequest request) {
        log.warn("Command error: {}", ex.getCode(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(ApiExternalException.class)
    public ResponseEntity<ApiError> handleApiExternal(ApiExternalException ex, HttpServletRequest request) {
        log.error("External API error: {}", ex.getCode(), ex);
        return build(HttpStatus.BAD_GATEWAY, "error.title.external_api", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        log.warn("Method not supported: {}", ex.getMessage(), ex);
        return buildRaw(HttpStatus.METHOD_NOT_ALLOWED, HttpStatus.METHOD_NOT_ALLOWED.getReasonPhrase(), ex.getMessage(), request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        log.warn("Media type not supported: {}", LogSanitizer.sanitize(ex.getMessage()));
        return buildRaw(HttpStatus.UNSUPPORTED_MEDIA_TYPE, HttpStatus.UNSUPPORTED_MEDIA_TYPE.getReasonPhrase(), ex.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleMessageNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Message not readable");
        return buildRaw(HttpStatus.BAD_REQUEST, HttpStatus.BAD_REQUEST.getReasonPhrase(), "Request body is invalid or missing", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.error("Data integrity violation", ex);
        return buildRaw(HttpStatus.CONFLICT, HttpStatus.CONFLICT.getReasonPhrase(), "Data integrity violation", request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        log.warn("Constraint violation: {}", ex.getMessage(), ex);
        return buildRaw(HttpStatus.BAD_REQUEST, msg("error.title.validation", null), ex.getMessage(), request);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiError> handleNoHandler(NoHandlerFoundException ex, HttpServletRequest request) {
        log.warn("No handler found: {} {}", ex.getHttpMethod(), ex.getRequestURL(), ex);
        return buildRaw(HttpStatus.NOT_FOUND, HttpStatus.NOT_FOUND.getReasonPhrase(), "The requested resource was not found", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneral(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "error.title.internal", "error.internal", null, request);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String titleKey, String messageKey, Object[] args, HttpServletRequest request) {
        return buildRaw(status, msg(titleKey, null), msg(messageKey, args), request);
    }

    private ResponseEntity<ApiError> buildRaw(HttpStatus status, String error, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), error, message, request.getRequestURI()));
    }

    private String msg(String key, Object[] args) {
        return messageManager.getMessage(key, args);
    }
}
