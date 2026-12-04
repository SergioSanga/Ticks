package com.ticks.notification.security;

import com.ticks.notification.constants.SecurityConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAuthenticationFilterTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private HandlerExceptionResolver handlerExceptionResolver;

    private UserAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new UserAuthenticationFilter(handlerExceptionResolver);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void whenNoUserIdHeader_setsAnonymousAuth() throws Exception {
        filter.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isNull();
        assertThat(auth.getAuthorities()).isEmpty();
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(handlerExceptionResolver);
    }

    @Test
    void whenBlankUserIdHeader_setsAnonymousAuth() throws Exception {
        when(request.getHeader(SecurityConstants.USER_ID_HEADER)).thenReturn("   ");

        filter.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void whenValidUserIdHeader_setsAuthentication() throws Exception {
        UUID userId = UUID.randomUUID();
        when(request.getHeader(SecurityConstants.USER_ID_HEADER)).thenReturn(userId.toString());

        filter.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isEqualTo(userId);
        assertThat(auth.getCredentials()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void whenInvalidUserIdHeader_usesExceptionResolver() throws Exception {
        when(request.getHeader(SecurityConstants.USER_ID_HEADER)).thenReturn("not-a-uuid");

        filter.doFilterInternal(request, response, filterChain);

        verify(handlerExceptionResolver).resolveException(eq(request), eq(response), eq(null), any(IllegalArgumentException.class));
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void whenRoleHeaderPresent_addsRoleAuthority() throws Exception {
        UUID userId = UUID.randomUUID();
        when(request.getHeader(SecurityConstants.USER_ID_HEADER)).thenReturn(userId.toString());
        when(request.getHeader(SecurityConstants.USER_ROLE_HEADER)).thenReturn("ADMIN");

        filter.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getAuthorities())
                .hasSize(1)
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void whenPermissionsHeaderPresent_addsPermissionAuthorities() throws Exception {
        UUID userId = UUID.randomUUID();
        when(request.getHeader(SecurityConstants.USER_ID_HEADER)).thenReturn(userId.toString());
        when(request.getHeader(SecurityConstants.USER_ROLE_HEADER)).thenReturn(null);
        when(request.getHeader(SecurityConstants.USER_PERMISSIONS_HEADER)).thenReturn("READ,WRITE");

        filter.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getAuthorities())
                .hasSize(2)
                .extracting("authority")
                .containsExactly("PERMISSION_READ", "PERMISSION_WRITE");
    }

    @Test
    void whenBothRoleAndPermissionsPresent_combinesAuthorities() throws Exception {
        UUID userId = UUID.randomUUID();
        when(request.getHeader(SecurityConstants.USER_ID_HEADER)).thenReturn(userId.toString());
        when(request.getHeader(SecurityConstants.USER_ROLE_HEADER)).thenReturn("OWNER");
        when(request.getHeader(SecurityConstants.USER_PERMISSIONS_HEADER)).thenReturn("READ");

        filter.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getAuthorities())
                .hasSize(2)
                .extracting("authority")
                .contains("ROLE_OWNER", "PERMISSION_READ");
    }

    @Test
    void whenPermissionsHeaderHasExtraSpaces_trimsCorrectly() throws Exception {
        UUID userId = UUID.randomUUID();
        when(request.getHeader(SecurityConstants.USER_ID_HEADER)).thenReturn(userId.toString());
        when(request.getHeader(SecurityConstants.USER_ROLE_HEADER)).thenReturn(null);
        when(request.getHeader(SecurityConstants.USER_PERMISSIONS_HEADER)).thenReturn(" READ , WRITE ");

        filter.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getAuthorities())
                .hasSize(2)
                .extracting("authority")
                .contains("PERMISSION_READ", "PERMISSION_WRITE");
    }
}
