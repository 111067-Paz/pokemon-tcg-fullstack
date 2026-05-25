package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.validators.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.validators.DeckValidatorService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Deck controller.
 */
@RestController
@RequestMapping("/api/decks")
@RequiredArgsConstructor
public class DeckController {

    private final DeckValidatorService deckValidatorService;

    /**
     * Validates a deck.
     *
     * @param deckId deck identifier
     * @return validation result
     */
    @Operation(summary = "Validate deck")
    @GetMapping("/{deckId}/validate")
    public DeckValidationResult validate(@PathVariable Long deckId) {
        return deckValidatorService.validate(deckId);
    }
}
