package ar.edu.utn.frc.tup.piii.exceptions;

// ── UserNotFoundException ──────────────────────────────────────────
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long id) {
        super("Jugador no encontrado con id: " + id);
    }
    public UserNotFoundException(String identifier) {
        super("Jugador no encontrado: " + identifier);
    }
}
