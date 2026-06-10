package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Exception thrown when two simultaneous actions are detected on the same game
 * (optimistic lock violation).
 */
public class ConcurrentActionException extends RuntimeException {
    public ConcurrentActionException(String message) {
        super(message);
    }
}
