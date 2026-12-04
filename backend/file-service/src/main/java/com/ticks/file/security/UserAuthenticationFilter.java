package com.ticks.file.security;

import com.ticks.file.constant.SecurityConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Slf4j
@Component
public class UserAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String userIdHeader = request.getHeader(SecurityConstants.USER_ID_HEADER);

        if (userIdHeader != null && !userIdHeader.isBlank()) {
            try {
                UUID userId = UUID.fromString(userIdHeader);
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userId, null, resolveAuthorities(request)
                        );
                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.debug("Authenticated request for user {}", userId);
            } catch (IllegalArgumentException e) {
                log.warn("Rejected request with invalid {} header value", SecurityConstants.USER_ID_HEADER);
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private Collection<SimpleGrantedAuthority> resolveAuthorities(HttpServletRequest request) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();

        String permissionsHeader = request.getHeader(SecurityConstants.USER_PERMISSIONS_HEADER);
        if (permissionsHeader != null && !permissionsHeader.isBlank()) {
            Stream.of(permissionsHeader.split(","))
                    .map(String::trim)
                    .filter(p -> !p.isBlank())
                    .map(p -> SecurityConstants.PERMISSION_AUTHORITY_PREFIX + p.toUpperCase())
                    .map(SimpleGrantedAuthority::new)
                    .forEach(authorities::add);
        }

        return authorities;
    }
}
