package ar.edu.utn.frc.tup.piii.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleUserNotFound_shouldReturn404() {
        UserNotFoundException ex = new UserNotFoundException(1L);
        ResponseEntity<Map<String, Object>> response = handler.handleUserNotFound(ex);

        assertEquals(404, response.getStatusCode().value());
        assertTrue(response.getBody().get("message").toString().contains("1"));
    }

    @Test
    void handleUserNotFound_withStringIdentifier() {
        UserNotFoundException ex = new UserNotFoundException("test@test.com");
        ResponseEntity<Map<String, Object>> response = handler.handleUserNotFound(ex);

        assertEquals(404, response.getStatusCode().value());
        assertTrue(response.getBody().get("message").toString().contains("test@test.com"));
    }

    @Test
    void handleDeckNotFound_shouldReturn404() {
        DeckNotFoundException ex = new DeckNotFoundException(10L);
        ResponseEntity<Map<String, Object>> response = handler.handleDeckNotFound(ex);

        assertEquals(404, response.getStatusCode().value());
        assertTrue(response.getBody().get("message").toString().contains("10"));
    }

    @Test
    void handleDeckAccess_shouldReturn403() {
        DeckAccessDeniedException ex = new DeckAccessDeniedException(10L);
        ResponseEntity<Map<String, Object>> response = handler.handleDeckAccess(ex);

        assertEquals(403, response.getStatusCode().value());
    }

    @Test
    void handleCardNotInDeck_shouldReturn404() {
        CardNotInDeckException ex = new CardNotInDeckException("xy1-1", 10L);
        ResponseEntity<Map<String, Object>> response = handler.handleCardNotInDeck(ex);

        assertEquals(404, response.getStatusCode().value());
        assertTrue(response.getBody().get("message").toString().contains("xy1-1"));
    }

    @Test
    void handleInvalidCredentials_shouldReturn401() {
        InvalidCredentialsException ex = new InvalidCredentialsException();
        ResponseEntity<Map<String, Object>> response = handler.handleInvalidCredentials(ex);

        assertEquals(401, response.getStatusCode().value());
    }

    @Test
    void handleBadCredentials_shouldReturn401() {
        BadCredentialsException ex = new BadCredentialsException("bad creds");
        ResponseEntity<Map<String, Object>> response = handler.handleBadCredentials(ex);

        assertEquals(401, response.getStatusCode().value());
        assertEquals("Email o contraseña incorrectos.", response.getBody().get("message"));
    }

    @Test
    void handleDisabled_shouldReturn401() {
        DisabledException ex = new DisabledException("disabled");
        ResponseEntity<Map<String, Object>> response = handler.handleDisabled(ex);

        assertEquals(401, response.getStatusCode().value());
        assertEquals("La cuenta está desactivada.", response.getBody().get("message"));
    }

    @Test
    void handleGeneric_shouldReturn500() {
        Exception ex = new RuntimeException("generic error");
        ResponseEntity<Map<String, Object>> response = handler.handleGeneric(ex);

        assertEquals(500, response.getStatusCode().value());
        assertEquals("Error interno del servidor. Intentá de nuevo más tarde.",
                response.getBody().get("message"));
    }
}
