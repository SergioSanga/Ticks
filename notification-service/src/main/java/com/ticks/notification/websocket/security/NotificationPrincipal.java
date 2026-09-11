package com.ticks.notification.websocket.security;

import java.security.Principal;

public record NotificationPrincipal(String name) implements Principal {

    @Override
    public String getName() {
        return name;
    }
}
