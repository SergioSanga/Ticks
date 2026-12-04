package com.ticks.message.websocket.exception;

import com.ticks.message.exception.LocalizedException;

public class WebSocketBadRequestException extends LocalizedException {

    public WebSocketBadRequestException(String code) {
        super(code);
    }

    public WebSocketBadRequestException(String code, Object... args) {
        super(code, args);
    }
}
