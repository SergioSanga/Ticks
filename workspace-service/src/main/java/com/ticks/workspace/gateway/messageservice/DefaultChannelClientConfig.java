package com.ticks.workspace.gateway.messageservice;

import feign.Request;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Bean;

public class DefaultChannelClientConfig {
    @Bean
    public Request.Options defaultChannelTimeouts() {
        return new Request.Options(2, TimeUnit.SECONDS, 5, TimeUnit.SECONDS, false);
    }
}
