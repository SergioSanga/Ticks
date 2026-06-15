package com.ticks.auth.exception;

import com.ticks.auth.dto.response.CommonResponse;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.servlet.NoHandlerFoundException;

import jakarta.validation.ConstraintViolationException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final MessageSource messageSource;

    public GlobalExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @ExceptionHandler(MfaException.class)
    public ResponseEntity<CommonResponse> handleMfa(MfaException ex) {
        log.warn("MFA error: {}", ex.getCode(), ex);
        String message = msg(ex.getCode(), ex.getArgs());
        return response(HttpStatus.BAD_REQUEST, ex.getCode(), message);
    }

    @ExceptionHandler(EmailException.class)
    public ResponseEntity<CommonResponse> handleEmail(EmailException ex) {
        log.error("Email error", ex);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "EMAIL_ERROR", msg("error.email.send_failed", null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CommonResponse> handleValidation(MethodArgumentNotValidException ex) {
        log.warn("Validation error: {}", ex.getMessage(), ex);
        FieldError fieldError = ex.getBindingResult().getFieldErrors().getFirst();
        String field = fieldError.getField();
        String errorMessage = fieldError.getDefaultMessage();
        String message = "Campo: " + field + ", error: " + (errorMessage != null ? errorMessage : "Invalido");
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<CommonResponse> handleBadCredentials(BadCredentialsException ex) {
        log.warn("Bad credentials", ex);
        return response(HttpStatus.UNAUTHORIZED, "AUTH_FAILED", msg("error.auth.invalid_credentials", null));
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<CommonResponse> handleUsernameNotFound(UsernameNotFoundException ex) {
        log.warn("Username not found", ex);
        return response(HttpStatus.UNAUTHORIZED, "AUTH_FAILED", msg("error.auth.invalid_credentials", null));
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<CommonResponse> handleInvalidToken(InvalidTokenException ex) {
        log.warn("Invalid token: {}", ex.getCode(), ex);
        String message = msg(ex.getCode(), ex.getArgs());
        return response(HttpStatus.UNAUTHORIZED, ex.getCode(), message);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<CommonResponse> handleDuplicate(DuplicateResourceException ex) {
        log.warn("Duplicate resource: {}", ex.getCode(), ex);
        String message = msg(ex.getCode(), ex.getArgs());
        return response(HttpStatus.CONFLICT, ex.getCode(), message);
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<CommonResponse> handleInvalidPassword(InvalidPasswordException ex) {
        log.warn("Invalid password: {}", ex.getCode(), ex);
        String message = msg(ex.getCode(), ex.getArgs());
        return response(HttpStatus.BAD_REQUEST, ex.getCode(), message);
    }

    @ExceptionHandler(UserAlreadyDeletedException.class)
    public ResponseEntity<CommonResponse> handleAlreadyDeleted(UserAlreadyDeletedException ex) {
        log.warn("User already deleted: {}", ex.getCode(), ex);
        String message = msg(ex.getCode(), ex.getArgs());
        return response(HttpStatus.CONFLICT, ex.getCode(), message);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<CommonResponse> handleBadArgument(IllegalArgumentException ex) {
        log.warn("Bad argument: {}", ex.getMessage(), ex);
        return response(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<CommonResponse> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied", ex);
        return response(HttpStatus.FORBIDDEN, "FORBIDDEN", msg("error.access.denied", null));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<CommonResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Type mismatch: {}", ex.getName(), ex);
        String message = msg("error.param.invalid", new Object[]{ex.getName()});
        return response(HttpStatus.BAD_REQUEST, "INVALID_PARAM", message);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<CommonResponse> handleHandlerMethodValidation(HandlerMethodValidationException ex) {
        log.warn("Handler validation error: {}", ex.getMessage(), ex);
        String detail = ex.getAllValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream())
                .map(e -> e.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Invalid request");
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", detail);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<CommonResponse> handleMissingParam(MissingServletRequestParameterException ex) {
        log.warn("Missing parameter: {}", ex.getParameterName(), ex);
        String message = msg("error.param.missing", new Object[]{ex.getParameterName()});
        return response(HttpStatus.BAD_REQUEST, "MISSING_PARAM", message);
    }

    @ExceptionHandler(ProcessErrorException.class)
    public ResponseEntity<CommonResponse> handleProcessError(ProcessErrorException ex) {
        log.error("Process error", ex);
        return response(HttpStatus.BAD_REQUEST, "PROCESS_ERROR", ex.getMessage());
    }

    @ExceptionHandler(CommandException.class)
    public ResponseEntity<CommonResponse> handleCommandError(CommandException ex) {
        log.error("Command error", ex);
        return response(HttpStatus.BAD_REQUEST, "COMMAND_ERROR", ex.getMessage());
    }

    @ExceptionHandler(ApiExternalException.class)
    public ResponseEntity<CommonResponse> handleApiExternal(ApiExternalException ex) {
        log.error("External API error", ex);
        return response(HttpStatus.BAD_GATEWAY, "API_EXTERNAL_ERROR", ex.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<CommonResponse> handleUserNotFound(UserNotFoundException ex) {
        log.warn("User not found: {}", ex.getMessage(), ex);
        return response(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<CommonResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        log.warn("Method not supported: {}", ex.getMessage(), ex);
        return response(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", ex.getMessage());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<CommonResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        log.warn("Media type not supported: {}", ex.getMessage(), ex);
        return response(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "MEDIA_TYPE_NOT_SUPPORTED", ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CommonResponse> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        log.warn("Message not readable: {}", ex.getMessage(), ex);
        return response(HttpStatus.BAD_REQUEST, "MALFORMED_BODY", "Request body is invalid or missing");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<CommonResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.error("Data integrity violation", ex);
        return response(HttpStatus.CONFLICT, "DATA_INTEGRITY_ERROR", "Data integrity violation");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<CommonResponse> handleConstraintViolation(ConstraintViolationException ex) {
        log.warn("Constraint violation: {}", ex.getMessage(), ex);
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage());
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<CommonResponse> handleNoHandler(NoHandlerFoundException ex) {
        log.warn("No handler found: {} {}", ex.getHttpMethod(), ex.getRequestURL(), ex);
        return response(HttpStatus.NOT_FOUND, "NOT_FOUND", "The requested resource was not found");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CommonResponse> handleGeneral(Exception ex) {
        log.error("Unhandled exception", ex);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", msg("error.internal", null));
    }

    private ResponseEntity<CommonResponse> response(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new CommonResponse(code, message));
    }

    private String msg(String key, Object[] args) {
        return messageSource.getMessage(key, args, key, LocaleContextHolder.getLocale());
    }
}
