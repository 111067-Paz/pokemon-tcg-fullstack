package ar.edu.utn.frc.tup.piii.exception;

/** Credenciales incorrectas en el login. HTTP 401. */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Email o contraseña incorrectos.");
    }
}
