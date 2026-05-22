package ar.edu.utn.frc.tup.piii.exceptions;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class GameNotFoundExceptionTest {

    @Test
    @DisplayName("Constructor: sets message correctly")
    void constructor_setsMessage() {
        String msg = "Game not found";
        GameNotFoundException exception = new GameNotFoundException(msg);
        assertEquals(msg, exception.getMessage());
    }

    @Test
    @DisplayName("Constructor: sets message and cause correctly")
    void constructor_setsMessageAndCause() {
        String msg = "Game not found error";
        Throwable cause = new IllegalArgumentException("Invalid ID");
        GameNotFoundException exception = new GameNotFoundException(msg, cause);
        assertEquals(msg, exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}
