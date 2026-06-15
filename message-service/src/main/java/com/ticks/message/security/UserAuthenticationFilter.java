package com.ticks.message.security;

import com.ticks.message.constants.SecurityConstants;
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

@Component
@Slf4j
public class UserAuthenticationFilter extends OncePerRequestFilter {

    private static final String USER_ID_HEADER = SecurityConstants.USER_ID_HEADER;
    private static final String USER_ROLE_HEADER = SecurityConstants.USER_ROLE_HEADER;
    private static final String USER_PERMISSIONS_HEADER = SecurityConstants.USER_PERMISSIONS_HEADER;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        authenticateRequest(request);
        filterChain.doFilter(request, response);
    }

    private void authenticateRequest(HttpServletRequest request) {
        String userIdHeader = request.getHeader(USER_ID_HEADER);
        if (userIdHeader == null || userIdHeader.isBlank()) {
            return;
        }

        try {
            UsernamePasswordAuthenticationToken authentication =
                    buildAuthentication(userIdHeader, request);

            SecurityContextHolder.getContext().setAuthentication(authentication);
            log.debug("Authenticated request for user {}", authentication.getPrincipal());
        } catch (IllegalArgumentException ignored) {
            log.warn("Rejected request with invalid {} header value", USER_ID_HEADER);
            SecurityContextHolder.clearContext();
        }
    }

    private UsernamePasswordAuthenticationToken buildAuthentication(
            String userIdHeader,
            HttpServletRequest request) {

        UUID userId = UUID.fromString(userIdHeader);

        return new UsernamePasswordAuthenticationToken(
                userId,
                null,
                resolveAuthorities(request)
        );
    }

    private Collection<SimpleGrantedAuthority> resolveAuthorities(HttpServletRequest request) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();

        addRoleAuthority(request, authorities);
        addPermissionAuthorities(request, authorities);

        return authorities;
    }

    private void addRoleAuthority(
            HttpServletRequest request,
            Collection<SimpleGrantedAuthority> authorities) {

        String roleHeader = request.getHeader(USER_ROLE_HEADER);
        if (roleHeader == null || roleHeader.isBlank()) {
            return;
        }

        authorities.add(
                new SimpleGrantedAuthority(
                        SecurityConstants.ROLE_AUTHORITY_PREFIX
                                + roleHeader.trim().toUpperCase()
                )
        );
    }

    private void addPermissionAuthorities(
            HttpServletRequest request,
            Collection<SimpleGrantedAuthority> authorities) {

        String permissionsHeader = request.getHeader(USER_PERMISSIONS_HEADER);
        if (permissionsHeader == null || permissionsHeader.isBlank()) {
            return;
        }

        Stream.of(permissionsHeader.split(","))
                .map(String::trim)
                .filter(permission -> !permission.isBlank())
                .map(permission ->
                        SecurityConstants.PERMISSION_AUTHORITY_PREFIX
                                + permission.toUpperCase())
                .map(SimpleGrantedAuthority::new)
                .forEach(authorities::add);
    }
}
