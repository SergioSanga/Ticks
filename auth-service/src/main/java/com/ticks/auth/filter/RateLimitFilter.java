package com.ticks.auth.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ticks.auth.config.RateLimitProperties;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.response.ApiError;
import com.ticks.auth.entity.LoginAttemptEntity;
import com.ticks.auth.i18n.MessageManager;
import com.ticks.auth.repository.LoginAttemptRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final String X_FORWARDED_FOR = "X-Forwarded-For";

    private final RateLimitProperties rateLimitProperties;
    private final LoginAttemptRepository loginAttemptRepository;
    private final MessageManager messageManager;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(RateLimitProperties rateLimitProperties,
                           LoginAttemptRepository loginAttemptRepository,
                           MessageManager messageManager) {
        this.rateLimitProperties = rateLimitProperties;
        this.loginAttemptRepository = loginAttemptRepository;
        this.messageManager = messageManager;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if (!isLoginRequest(path, method)) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = resolveClientIp(request);

        int attempts = loginAttemptRepository.countByIpAddressAndCreatedAtAfter(
                clientIp, LocalDateTime.now().minusMinutes(rateLimitProperties.windowMinutes()));

        if (attempts >= rateLimitProperties.maxAttempts()) {
            log.warn("Rate limit exceeded for IP: {}", clientIp);
            writeRateLimitResponse(response);
            return;
        }

        loginAttemptRepository.save(new LoginAttemptEntity(clientIp, null));

        filterChain.doFilter(request, response);
    }

    private boolean isLoginRequest(String path, String method) {
        return HttpMethod.POST.matches(method)
                && path.equals(ApiRoutes.AUTH + ApiRoutes.LOGIN);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xff = request.getHeader(X_FORWARDED_FOR);
        if (xff != null && !xff.isBlank() && !xff.equalsIgnoreCase("unknown")) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void writeRateLimitResponse(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(rateLimitProperties.windowMinutes() * 60));
        response.setContentType("application/json");

        ApiError error = new ApiError(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                messageManager.getMessage("error.title.rate_limit"),
                messageManager.getMessage("error.rate_limit.exceeded"),
                null
        );

        objectMapper.writeValue(response.getWriter(), error);
    }

    @Scheduled(fixedRateString = "${application.rate-limit.cleanup-interval-ms:300000}")
    public void cleanupOldEntries() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(rateLimitProperties.windowMinutes() * 2);
        int deleted = loginAttemptRepository.deleteByCreatedAtBefore(cutoff);
        if (deleted > 0) {
            log.debug("Cleaned up {} expired login attempt entries", deleted);
        }
    }
}
