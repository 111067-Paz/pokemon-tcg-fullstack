package ar.edu.utn.frc.tup.piii.exceptions;

/** Credenciales incorrectas en el login. HTTP 401. */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Email o contraseña incorrectos.");
    }
}
