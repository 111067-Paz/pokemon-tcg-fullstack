package ar.edu.utn.frc.tup.piii.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for creating a new match.
 *
 * <p>Contains the ID of the deck that the authenticated player
 * will use for the match.</p>
 */
public record CreateMatchRequest(
    @NotNull(message = "Deck ID is required")
    Long deckId,
    String name
) {
}
