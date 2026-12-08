package com.serverpilot.app.user;

import com.serverpilot.app.config.JwtUtil;
import com.serverpilot.app.user.dto.AuthRequest;
import com.serverpilot.app.user.dto.AuthResponse;
import com.serverpilot.app.user.entity.UserEntity;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Rest Controller for user registration, login, token refresh
 * and logout using JWT and HTTP-only cookies.
 *
 * @author karthicknathan
 * @since Dec 02, 2026
 */
@RestController
@RequestMapping("/api/auth")
public class UserController {
    private final UserRepository userRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserController(UserRepository userRepository, UserService userService, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /**
     * Registers a new user in the system.
     *
     * @param authRequest The {@code AuthRequestDto} containing user details carried from client.
     * @param request     The {@code HttpServletRequest} being processed.
     *
     * @return A {@code ResponseEntity} with success message if user register is successful.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest authRequest, HttpServletRequest request) {
        if (authRequest.username() == null || authRequest.username().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Username is required."));
        }
        if (authRequest.password() == null || authRequest.password().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Password is required."));
        }
        if (userRepository.existsByUsername(authRequest.username().trim())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Username is already taken."));
        }
        UserEntity savedUser = userService.register(authRequest);
        return userService.buildAuthResponseWithCookies(savedUser, request, "Registered successfully.");
    }

    /**
     * Authenticates a user and generates a JWT token.
     *
     * @param authRequest The {@code AuthRequestDto} containing login credentials.
     * @param request     The {@code HttpServletRequest} being processed.
     *
     * @return A {@code ResponseEntity} with success message if user authentication is successful.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest authRequest, HttpServletRequest request) {
        if (authRequest.username() == null || authRequest.password() == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Username and password are required."));
        }
        UserEntity user = userRepository.findByUsername(authRequest.username().trim()).orElse(null);
        if (user == null || !passwordEncoder.matches(authRequest.password(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid username or password."));
        }
        return userService.buildAuthResponseWithCookies(user, request, "Logged in successfully.");
    }

    /**
     * Clears the auth cookie so the browser no longer sends the JWT on later requests.
     *
     * @param request The {@code HttpServletRequest} being processed.
     *
     * @return Empty success response after expiring the auth cookie.
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        boolean isSecureSite = JwtUtil.isSecureRequest(request);
        ResponseCookie clearAccess = jwtUtil.buildCookie(UserService.ACCESS_TOKEN, "", isSecureSite);
        ResponseCookie clearRefresh = jwtUtil.buildCookie(UserService.REFRESH_TOKEN, "", isSecureSite);

        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, clearAccess.toString()).header(HttpHeaders.SET_COOKIE, clearRefresh.toString()).body(Map.of("message", "Logged out successfully."));
    }

    /**
     * Returns the currently authenticated user's profile.
     *
     * @param authentication The current authenticated user.
     *
     * @return A {@code ResponseEntity} with success message and current user details.
     */
    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        UserEntity currentUser = UserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "User is Not authenticated."));
        }
        return ResponseEntity.ok(new AuthResponse(currentUser.getId(), currentUser.getUsername(), currentUser.getEmail(), "Authenticated."));
    }


    /**
     * Generates a new Refresh Token for the request.
     *
     * @param request The {@code HttpServletRequest} being processed.
     *
     * @return A {@code ResponseEntity} with user details and the refresh token.
     */
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(HttpServletRequest request) {
        String refreshToken = JwtUtil.getCookieValue(request, UserService.REFRESH_TOKEN);
        if (refreshToken == null || !jwtUtil.isTokenValid(refreshToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or Expired Token."));
        }
        return userService.refreshToken(request, refreshToken);
    }
}