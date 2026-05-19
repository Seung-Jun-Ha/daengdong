package com.daengdong.daengdong.security;

import com.daengdong.daengdong.dto.response.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    private static final List<String> PROTECTED_PREFIXES = List.of(
            "/api/users",
            "/api/dogs",
            "/api/walks",
            "/api/badges",
            "/api/favorite-hospitals",
            "/api/notifications",
            "/api/push",
            "/api/files",
            "/api/courses"
    );

    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/api/courses/recommendations"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !requiresAuth(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        try {
            jwtUtil.resolveToken(authHeader);
            filterChain.doFilter(request, response);
        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.fail("UNAUTHORIZED", e.getMessage())));
        }
    }

    private boolean requiresAuth(String uri) {
        if (PUBLIC_PREFIXES.stream().anyMatch(uri::startsWith)) {
            return false;
        }
        return PROTECTED_PREFIXES.stream().anyMatch(uri::startsWith);
    }
}
