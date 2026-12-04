package com.ticks.file.exception;

import com.ticks.file.dto.response.ApiError;
import com.ticks.file.i18n.MessageManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final MessageManager messageManager;

    public GlobalExceptionHandler(MessageManager messageManager) {
        this.messageManager = messageManager;
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        log.warn("Not found: {}", ex.getCode(), ex);
        return build(HttpStatus.NOT_FOUND, "error.title.not_found", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
        log.warn("Forbidden: {}", ex.getCode(), ex);
        return build(HttpStatus.FORBIDDEN, "error.title.forbidden", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ApiError> handleStorage(StorageException ex, HttpServletRequest request) {
        log.error("Storage error: {}", ex.getCode(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "error.title.storage", ex.getCode(), ex.getArgs(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        FieldError fieldError = ex.getBindingResult().getFieldErrors().getFirst();
        String detail = fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : msg("error.validation.invalid", null);
        String message = msg("error.validation.field", new Object[]{fieldError.getField(), detail});
        log.warn("Validation error: {}", message);
        return buildRaw(HttpStatus.BAD_REQUEST, msg("error.title.validation", null), message, request);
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

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        log.warn("Missing parameter: {}", ex.getParameterName(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", "error.param.missing", new Object[]{ex.getParameterName()}, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        log.warn("Method not supported: {}", ex.getMessage(), ex);
        return buildRaw(HttpStatus.METHOD_NOT_ALLOWED, HttpStatus.METHOD_NOT_ALLOWED.getReasonPhrase(), ex.getMessage(), request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        log.warn("Media type not supported: {}", ex.getMessage(), ex);
        return buildRaw(HttpStatus.UNSUPPORTED_MEDIA_TYPE, HttpStatus.UNSUPPORTED_MEDIA_TYPE.getReasonPhrase(), ex.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleMessageNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Message not readable: {}", ex.getMessage(), ex);
        return build(HttpStatus.BAD_REQUEST, "error.title.bad_request", "error.request.body", null, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.error("Data integrity violation", ex);
        return build(HttpStatus.CONFLICT, "error.title.conflict", "error.data.integrity", null, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        log.warn("Constraint violation: {}", ex.getMessage(), ex);
        return buildRaw(HttpStatus.BAD_REQUEST, msg("error.title.validation", null), ex.getMessage(), request);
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
