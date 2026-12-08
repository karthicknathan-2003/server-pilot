package com.serverpilot.app.config;

import com.serverpilot.app.user.UserRepository;
import com.serverpilot.app.user.UserService;
import com.serverpilot.app.user.entity.UserEntity;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * JWT authentication filter that validates JWT tokens on each request. Extracts and
 * validates the JWT token from the Authorization header, then sets the authentication
 * context if the token is valid.
 *
 * @author karthicknathan
 * @since Dec 04, 2026
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtFilter(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    /**
     * Filters incoming HTTP requests to validate JWT tokens. Extracts the token from the
     * Authorization header, validates it, and sets the security context if valid.
     * Returns an error response if the token is expired.
     *
     * @param request     The {@code HttpServletRequest} being processed.
     * @param response    The {@code HttpServletResponse} to send back.
     * @param filterChain The {@code FilterChain} to continue processing the request.
     *
     * @throws ServletException If a servlet-specific error occurs.
     * @throws IOException      If an I/O error occurs during request processing.
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (token == null || !jwtUtil.isTokenValid(token)) {
            filterChain.doFilter(request, response);
            return;
        }
        String username = jwtUtil.extractUsername(token);
        if (username != null) {
            UserEntity user = userRepository.findByUsername(username).orElse(null);
            if (user != null) {
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(user, null, Collections.emptyList());
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        filterChain.doFilter(request, response);
    }

    /**
     * Supports both the new HttpOnly cookie flow and the old Authorization header flow.
     *
     * @param request Incoming request to inspect.
     *
     * @return Resolved JWT token or null when no token was supplied.
     */
    private String resolveToken(HttpServletRequest request) {
        // Read from HTTP-only cookie "access_token".
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (UserService.ACCESS_TOKEN.equals(cookie.getName()) &&
                        cookie.getValue() != null && !cookie.getValue().isBlank()) {
                    return cookie.getValue();
                }
            }
        }
        // Fallback to Authorization: Bearer <token> header.
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }
}