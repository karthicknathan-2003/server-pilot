package com.serverpilot.app.config;

import com.serverpilot.app.user.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * Utility or service class for handling JWT operations. Provides methods for token generation,
 * validation, and username extraction. Uses HS512 signature algorithm for token signing.
 *
 * @author karthicknathan
 * @since Dec 05, 2026
 */
@Service
public class JwtUtil {
    public static final String HTTPS = "https";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expiration}")
    private long accessTokenExpirationMs;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpirationMs;

    /**
     * Builds the HMAC-SHA signing key from the configured secret string.
     * Called internally whenever a token is created or verified.
     *
     * @return A {@link SecretKey} derived from the app secret.
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Creates a short-lived access token for the given user.
     *
     * <p>The {@code userId} is set as the JWT subject. Extra claims like email
     * and avatar are embedded so the frontend can read them without a separate
     * API call.</p>
     *
     * @param userId      The user's unique ID (UUID from the DB).
     * @param extraClaims Additional payload to embed (e.g. {@code email}, {@code name}).
     *
     * @return a signed JWT string, valid for the configured access token duration.
     */
    public String generateAccessToken(String userId, Map<String, Object> extraClaims) {
        return Jwts.builder()
                .setClaims(extraClaims)
                .setSubject(userId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenExpirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Creates a long-lived refresh token for the given user.
     *
     * <p>Carries only the {@code userId}, no profile data. Since it's
     * stored in the DB and never read by the frontend directly.</p>
     *
     * @param userId The user's unique ID.
     *
     * @return A signed JWT string, valid for the configured refresh token duration.
     */
    public String generateRefreshToken(String userId) {
        return Jwts.builder()
                .setSubject(userId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshTokenExpirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Checks whether a token is safe to trust.
     *
     * <p>Returns {@code false} if the token is expired, has an invalid signature,
     * or is malformed in any way.</p>
     *
     * @param token The raw JWT string to check.
     *
     * @return {@code true} If the token is valid and not expired, {@code false} otherwise.
     */
    public boolean isTokenValid(String token) {
        try {
            extractAllClaims(token); // throws on any problem
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Parses and returns all claims from inside the token.
     * Throws a JJWT exception if the token is expired or the signature doesn't match.
     *
     * @param token The raw JWT string to parse.
     *
     * @return The decoded {@link Claims} payload.
     */
    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Reads the {@code userId} from the token's subject claim.
     *
     * @param token A valid JWT string.
     *
     * @return The userId embedded when the token was created.
     */
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * Retrieves the access token expiration duration in seconds.
     *
     * @return The access token expiration duration in seconds
     */
    private long getAccessTokenDurationSeconds() {
        return accessTokenExpirationMs / 1000;
    }

    /**
     * Retrieves the refresh token expiration duration in seconds.
     *
     * @return The refresh token expiration duration in seconds
     */
    private long getRefreshTokenDurationSeconds() {
        return refreshTokenExpirationMs / 1000;
    }

    /**
     * Determines whether the original client request was made over HTTPS.
     *
     * <p>In many cloud environments, HTTPS/TLS is terminated by a reverse proxy,
     * load balancer, or ingress gateway before the request reaches the application.
     * These components typically forward the original protocol using standard
     * forwarding headers such as "X-Forwarded-Proto".<p/>
     *
     * <p>This check ensures cookies can be marked as Secure when the client
     * accessed the application via HTTPS, even if the backend itself receives
     * the request over plain HTTP.<p/>
     *
     * @param request The incoming HTTP request.
     *
     * @return True if the original client request used HTTPS; otherwise false.
     */
    public static boolean isSecureRequest(HttpServletRequest request) {
        // Render and similar platforms forward the original protocol in this header after TLS termination.
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        return request.isSecure() || HTTPS.equalsIgnoreCase(forwardedProto);
    }

    /**
     * Creates the HttpOnly cookie that carries the JWT for authenticated requests.
     *
     * @param name          Name of the cookie to build.
     * @param value         Signed JWT token to be stored in a cookie.
     * @param secureRequest A Flag indicate the secure request.
     *
     * @return Constructed Response Cookie.
     */
    public ResponseCookie buildCookie(String name, String value, boolean secureRequest) {
        long maxAgeSeconds = UserService.REFRESH_TOKEN.equalsIgnoreCase(name) ?
                getRefreshTokenDurationSeconds() : getAccessTokenDurationSeconds();
        String sameSitePolicy = secureRequest ? "None" : "Lax";
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secureRequest)
                .path("/")
                .maxAge(maxAgeSeconds)
                .sameSite(sameSitePolicy)
                .build();
    }

    /**
     * Retrieves the value of a cookie by its name from the HTTP request.
     *
     * @param request The HTTP request containing the cookies.
     * @param name    The name of the cookie to retrieve.
     *
     * @return The cookie value if a matching cookie is found. Otherwise, {@code null}.
     */
    public static String getCookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (name.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}