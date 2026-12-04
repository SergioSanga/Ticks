package com.ticks.message.websocket.exception;

import com.ticks.message.exception.LocalizedException;

public class WebSocketNotFoundException extends LocalizedException {

    public WebSocketNotFoundException(String code) {
        super(code);
    }

    public WebSocketNotFoundException(String code, Object... args) {
        super(code, args);
    }
}
