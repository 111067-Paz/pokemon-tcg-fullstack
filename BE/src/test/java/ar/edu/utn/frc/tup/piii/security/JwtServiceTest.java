package ar.edu.utn.frc.tup.piii.security;

import org.junit.jupiter.api.BeforeEach;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private JwtService jwtService;

    private final String secret = "Zm9yLXRlc3Qtc2VjcmV0LWtleS1mb3ItdGVzdGluZy1hbmQtbW9yZS0yNTYtYml0cyE=";
    private final long expiration = 86400000;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", secret);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", expiration);
    }

    @Test
    void generateToken_shouldCreateValidToken() {
        String token = jwtService.generateToken("test@example.com");
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void extractEmail_shouldReturnCorrectEmail() {
        String token = jwtService.generateToken("test@example.com");
        String email = jwtService.extractEmail(token);
        assertEquals("test@example.com", email);
    }

    @Test
    void isTokenValid_shouldReturnTrueForValidToken() {
        String token = jwtService.generateToken("test@example.com");
        assertTrue(jwtService.isTokenValid(token, "test@example.com"));
    }

    @Test
    void isTokenValid_shouldReturnFalseForWrongEmail() {
        String token = jwtService.generateToken("test@example.com");
        assertFalse(jwtService.isTokenValid(token, "wrong@example.com"));
    }

    @Test
    void isTokenExpired_shouldReturnFalseForNewToken() {
        String token = jwtService.generateToken("test@example.com");
        assertFalse(jwtService.isTokenExpired(token));
    }

    @Test
    void extractExpiration_shouldReturnFutureDate() {
        String token = jwtService.generateToken("test@example.com");
        Date expirationDate = jwtService.extractExpiration(token);
        assertTrue(expirationDate.after(new Date()));
    }

    @Test
    void extractClaim_shouldReturnSubject() {
        String token = jwtService.generateToken("test@example.com");
        String email = jwtService.extractClaim(token, Claims::getSubject);
        assertEquals("test@example.com", email);
    }

    @Test
    void extractAllClaims_privateMethod_shouldWorkViaReflection() throws Exception {
        String token = jwtService.generateToken("test@example.com");
        var method = JwtService.class.getDeclaredMethod("extractAllClaims", String.class);
        method.setAccessible(true);
        var claims = method.invoke(jwtService, token);
        assertNotNull(claims);
    }

    @Test
    void getSigningKey_privateMethod_shouldWorkViaReflection() throws Exception {
        var method = JwtService.class.getDeclaredMethod("getSigningKey");
        method.setAccessible(true);
        var key = method.invoke(jwtService);
        assertNotNull(key);
    }
}
