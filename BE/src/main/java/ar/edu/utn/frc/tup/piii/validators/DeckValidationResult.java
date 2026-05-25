package ar.edu.utn.frc.tup.piii.validators;

import java.util.List;

/**
 * Deck validation result.
 *
 * @param valid whether the deck is valid
 * @param errors validation errors
 */
public record DeckValidationResult(boolean valid, List<String> errors) {

    public DeckValidationResult {
        errors = errors == null ? List.of() : List.copyOf(errors);
    }
}
