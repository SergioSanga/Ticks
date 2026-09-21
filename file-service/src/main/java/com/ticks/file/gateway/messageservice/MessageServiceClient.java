package com.ticks.file.gateway.messageservice;

import java.util.UUID;

public interface MessageServiceClient {

    void removeMessageFilesByFileItem(UUID fileItemId);
}
