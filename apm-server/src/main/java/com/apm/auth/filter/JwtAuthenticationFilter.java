package com.apm.auth.filter;

import com.apm.auth.service.JwtService;
import com.apm.common.response.R;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    /**
     * Paths that require JWT authentication.
     */
    private static final List<String> PROTECTED_PATHS = Arrays.asList(
            "/api/admin/",
            "/api/stats/",
            "/api/endpoints/",
            "/api/errors/",
            "/api/topology/"
    );

    /**
     * Paths that should be excluded from JWT authentication.
     */
    private static final List<String> EXCLUDED_PATHS = Arrays.asList(
            "/api/auth/",
            "/api/ingest/",
            "/api/heartbeat/",
            "/api/health"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String requestPath = request.getRequestURI();

        // Skip non-protected paths
        if (!isProtectedPath(requestPath)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Extract token from Authorization header
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            writeUnauthorizedResponse(response, "Missing or invalid Authorization header");
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        try {
            Claims claims = jwtService.validateToken(token);

            // Set user info as request attributes for downstream controllers
            request.setAttribute("username", claims.getSubject());
            request.setAttribute("role", claims.get("role", String.class));

            filterChain.doFilter(request, response);
        } catch (JwtException e) {
            log.warn("JWT authentication failed: {}", e.getMessage());
            writeUnauthorizedResponse(response, "Invalid or expired token");
        }
    }

    private boolean isProtectedPath(String requestPath) {
        // First check exclusions
        for (String excluded : EXCLUDED_PATHS) {
            if (requestPath.startsWith(excluded)) {
                return false;
            }
        }
        // Then check protected paths
        for (String protectedPath : PROTECTED_PATHS) {
            if (requestPath.startsWith(protectedPath)) {
                return true;
            }
        }
        return false;
    }

    private void writeUnauthorizedResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        R<?> result = R.fail(2001, message);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
