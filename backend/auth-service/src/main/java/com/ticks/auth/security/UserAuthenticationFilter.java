package com.ticks.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.auth.dto.response.ApiError;
import com.ticks.auth.dto.transfer.AuthenticatedUser;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.enums.WorkspaceRole;
import com.ticks.auth.i18n.MessageManager;
import com.ticks.auth.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class UserAuthenticationFilter extends OncePerRequestFilter {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String ERROR_TITLE_KEY = "error.title.bad_request";
    private static final String INVALID_USER_ID_KEY = "error.auth.invalid_user_id";

    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final MessageManager messageManager;

    public UserAuthenticationFilter(UserRepository userRepository,
                                    ObjectMapper objectMapper,
                                    MessageManager messageManager) {
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.messageManager = messageManager;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String userIdHeader = request.getHeader(USER_ID_HEADER);

        if (userIdHeader != null && !userIdHeader.isBlank()) {
            Optional<UUID> userId = parseUserId(userIdHeader);
            if (userId.isEmpty()) {
                writeBadRequest(request, response);
                return;
            }

            Optional<UserEntity> user = userRepository.findById(userId.get());
            if (user.isEmpty()) {
                writeBadRequest(request, response);
                return;
            }

            setAuthentication(user.get());
        }

        filterChain.doFilter(request, response);
    }

    private Optional<UUID> parseUserId(String userIdHeader) {
        try {
            return Optional.of(UUID.fromString(userIdHeader));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private void setAuthentication(UserEntity user) {
        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        principal, null, List.of(createRoleAuthority(user)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private void writeBadRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                messageManager.getMessage(ERROR_TITLE_KEY),
                messageManager.getMessage(INVALID_USER_ID_KEY),
                request.getRequestURI());
        response.getWriter().write(objectMapper.writeValueAsString(error));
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
