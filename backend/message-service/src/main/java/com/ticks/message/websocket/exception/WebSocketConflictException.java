package com.ticks.message.websocket.exception;

import com.ticks.message.exception.LocalizedException;

public class WebSocketConflictException extends LocalizedException {

    public WebSocketConflictException(String code) {
        super(code);
    }

    public WebSocketConflictException(String code, Object... args) {
        super(code, args);
    }
}
