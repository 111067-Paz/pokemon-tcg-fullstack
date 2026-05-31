package ar.edu.utn.frc.tup.piii.dtos;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for joining an existing match.
 */
public record JoinMatchRequest(
    @NotNull(message = "Deck ID is required")
    Long deckId
) {
}
