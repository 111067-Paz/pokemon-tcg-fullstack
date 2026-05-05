package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Exception thrown when a game entity is not found.
 */
public class GameNotFoundException extends RuntimeException {

    /**
     * Constructor with message.
     *
     * @param message the exception message
     */
    public GameNotFoundException(String message) {
        super(message);
    }

    /**
     * Constructor with message and cause.
     *
     * @param message the exception message
     * @param cause the cause of the exception
     */
    public GameNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
