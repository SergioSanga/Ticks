package com.ticks.message.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.dto.response.ApiError;
import com.ticks.message.exception.DownstreamServiceException;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Component
@Slf4j
public class FeignErrorDecoder implements ErrorDecoder {

    private final ObjectMapper objectMapper;
    private final ErrorDecoder defaultDecoder = new ErrorDecoder.Default();

    public FeignErrorDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        String body;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.body().asInputStream(), StandardCharsets.UTF_8))) {
            body = reader.lines().collect(Collectors.joining());
        } catch (IOException | NullPointerException e) {
            log.warn("Could not read Feign response body for {}", methodKey);
            return defaultDecoder.decode(methodKey, response);
        }

        ApiError apiError;
        try {
            apiError = objectMapper.readValue(body, ApiError.class);
        } catch (Exception e) {
            log.warn("Could not parse Feign response body for {}: {}", methodKey, body);
            return defaultDecoder.decode(methodKey, response);
        }

        String serviceName = extractServiceName(methodKey);
        log.warn("Downstream {} returned {} {}: {}",
                serviceName, response.status(), apiError.path(), apiError.message());

        throw new DownstreamServiceException(
                serviceName,
                response.status(),
                apiError.message(),
                apiError.path());
    }

    private String extractServiceName(String methodKey) {
        String className = methodKey.substring(0, methodKey.indexOf('#'));
        String simpleName = className.substring(className.lastIndexOf('.') + 1);
        if (simpleName.endsWith("Client")) {
            simpleName = simpleName.substring(0, simpleName.length() - 6);
        }
        return simpleName.toLowerCase().replace("service", "-service");
    }
}
