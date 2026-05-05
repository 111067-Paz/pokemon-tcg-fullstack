package ar.edu.utn.frc.tup.piii.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for creating a new match.
 */
public record CreateMatchRequest(
    @NotNull(message = "Deck ID is required")
    Long deckId
) {
}
