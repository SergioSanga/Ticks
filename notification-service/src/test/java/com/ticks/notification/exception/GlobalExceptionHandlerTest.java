package com.ticks.notification.exception;

import com.ticks.notification.dto.response.ApiError;
import com.ticks.notification.i18n.MessageManager;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.MethodParameter;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GlobalExceptionHandlerTest {

    private MessageManager messageManager;

    @Mock
    private HttpServletRequest request;

    private StaticMessageSource messageSource;

    private GlobalExceptionHandler handler;

    private void stubMsg(String code, String returnValue) {
        messageSource.addMessage(code, Locale.getDefault(), returnValue);
    }

    @BeforeEach
    void setUp() {
        messageSource = new StaticMessageSource();
        messageManager = new MessageManager(messageSource);
        handler = new GlobalExceptionHandler(messageManager);
        when(request.getRequestURI()).thenReturn("/api/v1/notifications");
    }

    @Test
    void handleNotFound_returns404() {
        stubMsg("error.summary.notFound", "Not Found");
        stubMsg("error.notification.not_found", "Notification not found");

        NotFoundException ex = new NotFoundException("error.notification.not_found");
        ResponseEntity<ApiError> result = handler.handleNotFound(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(404);
        assertThat(result.getBody().error()).isEqualTo("Not Found");
        assertThat(result.getBody().message()).isEqualTo("Notification not found");
        assertThat(result.getBody().path()).isEqualTo("/api/v1/notifications");
    }

    @Test
    void handleBadRequest_returns400() {
        stubMsg("error.summary.invalidParams", "Invalid Parameters");
        stubMsg("error.bad", "Bad request");

        BadRequestException ex = new BadRequestException("error.bad");
        ResponseEntity<ApiError> result = handler.handleBadRequest(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(400);
        assertThat(result.getBody().error()).isEqualTo("Invalid Parameters");
    }

    @Test
    void handleConflict_returns409() {
        stubMsg("error.summary.conflict", "Conflict");
        stubMsg("error.conflict", "Resource conflict");

        ConflictException ex = new ConflictException("error.conflict");
        ResponseEntity<ApiError> result = handler.handleConflict(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(409);
        assertThat(result.getBody().error()).isEqualTo("Conflict");
    }

    @Test
    void handleForbidden_returns403() {
        stubMsg("error.summary.forbidden", "Forbidden");
        stubMsg("error.forbidden", "Access denied");

        ForbiddenException ex = new ForbiddenException("error.forbidden");
        ResponseEntity<ApiError> result = handler.handleForbidden(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(403);
        assertThat(result.getBody().error()).isEqualTo("Forbidden");
    }

    @Test
    void handleValidation_returns400() throws Exception {
        stubMsg("error.validation.field", "title: Invalid value");
        stubMsg("error.summary.invalidParams", "Invalid Parameters");

        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("dto", "title", "Invalid value");
        when(bindingResult.getFieldErrors()).thenReturn(java.util.List.of(fieldError));

        MethodParameter parameter = mock(MethodParameter.class);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<ApiError> result = handler.handleValidation(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(400);
        assertThat(result.getBody().message()).isEqualTo("title: Invalid value");
    }

    @Test
    void handleMissingHeader_returns400() {
        stubMsg("error.summary.invalidParams", "Invalid Parameters");
        stubMsg("error.validation.missingHeader", "Missing header: X-User-Id");

        MethodParameter parameter = mock(MethodParameter.class);
        MissingRequestHeaderException ex = new MissingRequestHeaderException("X-User-Id", parameter);

        ResponseEntity<ApiError> result = handler.handleMissingHeader(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(400);
        assertThat(result.getBody().message()).isEqualTo("Missing header: X-User-Id");
    }

    @Test
    void handleTypeMismatch_returns400() {
        stubMsg("error.summary.invalidParams", "Invalid Parameters");
        stubMsg("error.validation.typeMismatch", "Invalid type for: id");

        MethodParameter parameter = mock(MethodParameter.class);
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "bad-value", UUID.class, "id", parameter, null
        );

        ResponseEntity<ApiError> result = handler.handleTypeMismatch(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(400);
        assertThat(result.getBody().message()).isEqualTo("Invalid type for: id");
    }

    @Test
    void handleNotReadable_returns400() {
        stubMsg("error.summary.invalidParams", "Invalid Parameters");
        stubMsg("error.validation.notReadable", "Request body not readable");

        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("Malformed JSON");

        ResponseEntity<ApiError> result = handler.handleNotReadable(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(400);
        assertThat(result.getBody().message()).isEqualTo("Request body not readable");
    }

    @Test
    void handleAuthenticationException_returns401() {
        stubMsg("error.summary.unauthorized", "Unauthorized");

        BadCredentialsException ex = new BadCredentialsException("Bad credentials");

        ResponseEntity<ApiError> result = handler.handleAuthenticationException(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(401);
        assertThat(result.getBody().error()).isEqualTo("Unauthorized");
        assertThat(result.getBody().message()).isEqualTo("Bad credentials");
    }

    @Test
    void handleAccessDeniedException_returns403() {
        stubMsg("error.summary.forbidden", "Forbidden");

        AccessDeniedException ex = new AccessDeniedException("Access is denied");

        ResponseEntity<ApiError> result = handler.handleAccessDeniedException(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(403);
        assertThat(result.getBody().error()).isEqualTo("Forbidden");
        assertThat(result.getBody().message()).isEqualTo("Access is denied");
    }

    @Test
    void handleIllegalArgument_returns400() {
        stubMsg("error.summary.invalidParams", "Invalid Parameters");

        IllegalArgumentException ex = new IllegalArgumentException("Invalid argument");

        ResponseEntity<ApiError> result = handler.handleIllegalArgument(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(400);
        assertThat(result.getBody().error()).isEqualTo("Invalid Parameters");
        assertThat(result.getBody().message()).isEqualTo("Invalid argument");
    }

    @Test
    void handleGeneral_returns500() {
        stubMsg("error.summary.internalServer", "Internal Server Error");
        stubMsg("error.internal", "An unexpected error occurred");

        Exception ex = new Exception("Something broke");

        ResponseEntity<ApiError> result = handler.handleGeneral(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(500);
        assertThat(result.getBody().error()).isEqualTo("Internal Server Error");
        assertThat(result.getBody().message()).isEqualTo("An unexpected error occurred");
        assertThat(result.getBody().path()).isEqualTo("/api/v1/notifications");
    }
}
