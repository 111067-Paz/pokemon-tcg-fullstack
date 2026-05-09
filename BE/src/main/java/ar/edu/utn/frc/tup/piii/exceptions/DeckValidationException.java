package ar.edu.utn.frc.tup.piii.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Raised when a deck cannot be validated because it does not exist.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class DeckValidationException extends RuntimeException {

    public DeckValidationException(String message) {
        super(message);
    }
}
