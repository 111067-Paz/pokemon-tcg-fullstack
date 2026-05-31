package ar.edu.utn.frc.tup.piii.exceptions;

// Se lanza cuando un jugador intenta acceder a un mazo que no le pertenece
public class DeckAccessDeniedException extends RuntimeException {
    public DeckAccessDeniedException(Long deckId) {
        super("No tenés permiso para acceder al mazo con id: " + deckId);
    }
}
