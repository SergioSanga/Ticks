package com.ticks.message.websocket.exception;

import com.ticks.message.exception.LocalizedException;

public class WebSocketForbiddenException extends LocalizedException {

    public WebSocketForbiddenException(String code) {
        super(code);
    }

    public WebSocketForbiddenException(String code, Object... args) {
        super(code, args);
    }
}
