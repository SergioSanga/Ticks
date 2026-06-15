package com.ticks.auth.security;

import com.ticks.auth.dto.transfer.AuthenticatedUser;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.WorkspaceRole;
import com.ticks.auth.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Component
public class UserAuthenticationFilter extends OncePerRequestFilter {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final UserRepository userRepository;

    public UserAuthenticationFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String userIdHeader = request.getHeader(USER_ID_HEADER);

        if (userIdHeader != null && !userIdHeader.isBlank()) {
            try {
                UUID userId = UUID.fromString(userIdHeader);
                userRepository.findById(userId).ifPresent(user -> {
                    if (!user.isDeleted()) {
                        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail());
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        principal, null, List.of(createRoleAuthority(user)));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                });
            } catch (IllegalArgumentException ignored) {
            }
        }

        filterChain.doFilter(request, response);
    }

    private SimpleGrantedAuthority createRoleAuthority(UserEntity user) {
        String roleName = user.getRoleName();

        WorkspaceRole role = Arrays.stream(WorkspaceRole.values())
                .filter(r -> r.name().equalsIgnoreCase(roleName))
                .findFirst()
                .orElse(WorkspaceRole.MEMBER);

        return new SimpleGrantedAuthority(role.getAuthority());
    }
}
