package ar.edu.utn.frc.tup.piii.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Raised when a deck exists but does not satisfy the rules required to be used
 * in a match (e.g. wrong card count, energy balance, or missing basic Pokemon).
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class DeckValidationException extends RuntimeException {

    public DeckValidationException(String message) {
        super(message);
    }
}
