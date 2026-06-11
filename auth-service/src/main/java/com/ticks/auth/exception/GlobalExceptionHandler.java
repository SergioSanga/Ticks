package com.ticks.auth.exception;

import com.ticks.auth.dto.response.ApiError;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final MessageSource messageSource;

    public GlobalExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @ExceptionHandler(MfaException.class)
    public ResponseEntity<ApiError> handleMfa(MfaException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "error.title.mfa", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(EmailException.class)
    public ResponseEntity<ApiError> handleEmail(EmailException ex, HttpServletRequest request) {
        log.error("Email error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "error.title.email", "error.email.send_failed", null, request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse(msg("error.validation.invalid", null));
        return buildRaw(HttpStatus.BAD_REQUEST, msg("error.title.validation", null), details, request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "error.title.auth", "error.auth.invalid_credentials", null, request);
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ApiError> handleUsernameNotFound(UsernameNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "error.title.auth", "error.auth.invalid_credentials", null, request);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiError> handleInvalidToken(InvalidTokenException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "error.title.invalid_token", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> handleDuplicate(DuplicateResourceException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "error.title.conflict", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ApiError> handleInvalidPassword(InvalidPasswordException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "error.title.invalid_password", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(UserAlreadyDeletedException.class)
    public ResponseEntity<ApiError> handleAlreadyDeleted(UserAlreadyDeletedException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "error.title.conflict", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleBadArgument(IllegalArgumentException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", ex.getMessage(), null, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "error.title.forbidden", "error.access.denied", null, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", "error.param.invalid", new Object[]{ex.getName()}, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleHandlerMethodValidation(HandlerMethodValidationException ex, HttpServletRequest request) {
        String details = ex.getAllValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream())
                .map(e -> e.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse(msg("error.validation.invalid", null));
        return buildRaw(HttpStatus.BAD_REQUEST, msg("error.title.validation", null), details, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", "error.param.missing", new Object[]{ex.getParameterName()}, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneral(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "error.title.internal", "error.internal", null, request);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String titleKey, String messageKey, Object[] args, HttpServletRequest request) {
        return buildRaw(status, msg(titleKey, null), msg(messageKey, args), request);
    }

    private ResponseEntity<ApiError> buildRaw(HttpStatus status, String title, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), title, message, request.getRequestURI()));
    }

    private String msg(String key, Object[] args) {
        return messageSource.getMessage(key, args, key, LocaleContextHolder.getLocale());
    }
}
