package com.ticks.message.websocket.exception;

import com.ticks.message.exception.LocalizedException;

public class WebSocketAuthenticationException extends LocalizedException {

    public WebSocketAuthenticationException(String code) {
        super(code);
    }

    public WebSocketAuthenticationException(String code, Object... args) {
        super(code, args);
    }
}
