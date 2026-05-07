package ar.edu.utn.frc.tup.piii.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for creating a new match.
 * 
 * <p>This DTO is used to receive data when creating a new match. It contains
 * the ID of the deck that will be used for the match.</p>
 * 
 * <p>TODO: Update to include user context when User/Deck entities are implemented</p>
 */
public record CreateMatchRequest(
    @NotNull(message = "Deck ID is required")
    Long deckId
) {
}
