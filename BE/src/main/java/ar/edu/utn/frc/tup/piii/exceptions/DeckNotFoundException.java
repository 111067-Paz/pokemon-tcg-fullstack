package ar.edu.utn.frc.tup.piii.exceptions;

// ── DeckNotFoundException ──────────────────────────────────────────
public class DeckNotFoundException extends RuntimeException {
    public DeckNotFoundException(Long id) {
        super("Mazo no encontrado con id: " + id);
    }
}
