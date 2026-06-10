package ar.edu.utn.frc.tup.piii.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionClassesTest {

    @Test
    void cardNotFoundException_shouldHaveCorrectMessage() {
        CardNotFoundException ex = new CardNotFoundException("xy1-999");
        assertEquals("Card not found with apiId: xy1-999", ex.getMessage());
    }

    @Test
    void cardNotInDeckException_shouldHaveCorrectMessage() {
        CardNotInDeckException ex = new CardNotInDeckException("xy1-1", 10L);
        assertEquals("La carta 'xy1-1' no se encuentra en el mazo con id: 10", ex.getMessage());
    }

    @Test
    void deckAccessDeniedException_shouldHaveCorrectMessage() {
        DeckAccessDeniedException ex = new DeckAccessDeniedException(10L);
        assertEquals("No tenés permiso para acceder al mazo con id: 10", ex.getMessage());
    }

    @Test
    void deckNotFoundException_shouldHaveCorrectMessage() {
        DeckNotFoundException ex = new DeckNotFoundException(10L);
        assertEquals("Mazo no encontrado con id: 10", ex.getMessage());
    }

    @Test
    void invalidCredentialsException_shouldHaveCorrectMessage() {
        InvalidCredentialsException ex = new InvalidCredentialsException();
        assertEquals("Email o contraseña incorrectos.", ex.getMessage());
    }

    @Test
    void userNotFoundException_withLongId_shouldHaveCorrectMessage() {
        UserNotFoundException ex = new UserNotFoundException(1L);
        assertEquals("Jugador no encontrado con id: 1", ex.getMessage());
    }

    @Test
    void userNotFoundException_withStringIdentifier_shouldHaveCorrectMessage() {
        UserNotFoundException ex = new UserNotFoundException("test@test.com");
        assertEquals("Jugador no encontrado: test@test.com", ex.getMessage());
    }
}
