package com.ticks.message.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.ticks.message.dto.response.ErrorResponseDto;
import com.ticks.message.entity.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleUnreadableMessageReturnsFieldErrorForInvalidChannelVisibility() {
        InvalidFormatException invalidFormatException = InvalidFormatException.from(
                null,
                "Cannot deserialize ChannelType",
                "",
                Channel.ChannelType.class
        );
        invalidFormatException.prependPath(null, "visibility");
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "JSON parse error",
                invalidFormatException,
                null
        );

        ResponseEntity<ErrorResponseDto> response = handler.handleUnreadableMessage(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Validation error");
        assertThat(response.getBody().errors())
                .containsEntry("visibility", "Channel visibility must be PUBLIC or PRIVATE");
    }
}
