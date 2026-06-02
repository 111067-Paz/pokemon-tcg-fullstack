package ar.edu.utn.frc.tup.piii.security;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.function.Function;

/**
 * Servicio JWT — Member 2 (lucho).
 * Genera y valida tokens JWT para autenticación stateless.
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  INTEGRACIÓN OTROS MEMBERS                                      │
 * │                                                                 │
 * │  Member 6 (charli — WebSocket):                                │
 * │  Para validar el token en la conexión STOMP, inyectá           │
 * │  JwtService en tu WebSocketAuthInterceptor:                    │
 * │                                                                 │
 * │    String token = accessor.getFirstNativeHeader("Authorization")│
 * │    String email = jwtService.extractEmail(token.substring(7)); │
 * │    boolean valid = jwtService.isTokenValid(token, email);       │
 * │                                                                 │
 * │  Member 4 (lucas — Match):                                     │
 * │  No necesitás usar JwtService directamente. SecurityConfig      │
 * │  ya protege tus endpoints /api/matches/** automáticamente.     │
 * └─────────────────────────────────────────────────────────────────┘
 */
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpiration; // 24 horas por defecto

    // ── GENERACIÓN ───────────────────────────────────────────────────

    public String generateToken(String email) {
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    // ── VALIDACIÓN ───────────────────────────────────────────────────

    public boolean isTokenValid(String token, String email) {
        final String tokenEmail = extractEmail(token);
        return tokenEmail.equals(email) && !isTokenExpired(token);
    }

    public boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    // ── EXTRACCIÓN ───────────────────────────────────────────────────

    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    // ── PRIVATE ──────────────────────────────────────────────────────

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
