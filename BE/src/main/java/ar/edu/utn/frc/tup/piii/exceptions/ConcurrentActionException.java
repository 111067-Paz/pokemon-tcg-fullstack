package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Excepción lanzada cuando se detectan dos acciones simultáneas sobre una misma partida
 * (violación de bloqueo optimista).
 */
public class ConcurrentActionException extends RuntimeException {
    public ConcurrentActionException(String message) {
        super(message);
    }
}
