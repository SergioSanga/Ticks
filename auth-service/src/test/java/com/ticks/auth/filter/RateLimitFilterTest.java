package com.ticks.auth.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ticks.auth.config.RateLimitProperties;
import com.ticks.auth.i18n.MessageManager;
import com.ticks.auth.repository.LoginAttemptRepository;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    @Mock
    private LoginAttemptRepository loginAttemptRepository;

    @Mock
    private MessageManager messageManager;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());
    private RateLimitProperties rateLimitProperties;
    private RateLimitFilter rateLimitFilter;

    private static final int MAX_ATTEMPTS = 5;
    private static final int WINDOW_MINUTES = 1;

    @BeforeEach
    void setUp() {
        rateLimitProperties = new RateLimitProperties(MAX_ATTEMPTS, WINDOW_MINUTES);
        rateLimitFilter = new RateLimitFilter(rateLimitProperties, loginAttemptRepository, messageManager, objectMapper);
    }

    @Test
    void allowsRequestWhenUnderLimit() throws Exception {
        when(loginAttemptRepository.countByIpAddressAndCreatedAtAfter(anyString(), any(LocalDateTime.class)))
                .thenReturn(3);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        rateLimitFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertEquals(200, response.getStatus());
    }

    @Test
    void blocksRequestWhenOverLimit() throws Exception {
        when(loginAttemptRepository.countByIpAddressAndCreatedAtAfter(anyString(), any(LocalDateTime.class)))
                .thenReturn(MAX_ATTEMPTS);
        when(messageManager.getMessage("error.title.rate_limit")).thenReturn("Too many requests");
        when(messageManager.getMessage("error.rate_limit.exceeded"))
                .thenReturn("Too many requests. Please try again later.");

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        rateLimitFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        assertEquals(429, response.getStatus());
        assertEquals("60", response.getHeader("Retry-After"));
    }

    @Test
    void savesAttemptOnUnderLimit() throws Exception {
        when(loginAttemptRepository.countByIpAddressAndCreatedAtAfter(anyString(), any(LocalDateTime.class)))
                .thenReturn(0);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        rateLimitFilter.doFilterInternal(request, response, filterChain);

        verify(loginAttemptRepository).save(argThat(e -> e.getIpAddress() != null));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void differentIpsAreIndependent() throws Exception {
        when(loginAttemptRepository.countByIpAddressAndCreatedAtAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
                .thenReturn(MAX_ATTEMPTS);
        when(loginAttemptRepository.countByIpAddressAndCreatedAtAfter(eq("2.2.2.2"), any(LocalDateTime.class)))
                .thenReturn(2);
        when(messageManager.getMessage("error.title.rate_limit")).thenReturn("Too many requests");
        when(messageManager.getMessage("error.rate_limit.exceeded"))
                .thenReturn("Too many requests. Please try again later.");

        MockHttpServletRequest blockedRequest = new MockHttpServletRequest("POST", "/auth/login");
        blockedRequest.setRemoteAddr("1.1.1.1");
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
        FilterChain chain1 = mock(FilterChain.class);
        rateLimitFilter.doFilterInternal(blockedRequest, blockedResponse, chain1);
        verify(chain1, never()).doFilter(any(), any());
        assertEquals(429, blockedResponse.getStatus());

        MockHttpServletRequest allowedRequest = new MockHttpServletRequest("POST", "/auth/login");
        allowedRequest.setRemoteAddr("2.2.2.2");
        MockHttpServletResponse allowedResponse = new MockHttpServletResponse();
        FilterChain chain2 = mock(FilterChain.class);
        rateLimitFilter.doFilterInternal(allowedRequest, allowedResponse, chain2);
        verify(chain2).doFilter(allowedRequest, allowedResponse);
        assertEquals(200, allowedResponse.getStatus());
    }

    @Test
    void skipsNonLoginEndpoints() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/register");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        rateLimitFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(loginAttemptRepository);
    }

    @Test
    void resolvesClientIpFromXForwardedFor() throws Exception {
        when(loginAttemptRepository.countByIpAddressAndCreatedAtAfter(eq("10.0.0.1"), any(LocalDateTime.class)))
                .thenReturn(0);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.addHeader("X-Forwarded-For", "10.0.0.1, 10.0.0.2");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        rateLimitFilter.doFilterInternal(request, response, filterChain);

        verify(loginAttemptRepository).save(argThat(e -> "10.0.0.1".equals(e.getIpAddress())));
    }
}
