package ar.edu.utn.frc.tup.piii.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request DTO used to create or update a deck.
 */
public record DeckRequest(
        @NotBlank(message = "Deck name cannot be blank")
        @Size(max = 100, message = "Deck name must be at most 100 characters")
        String name,
        @Size(max = 500, message = "Deck description must be at most 500 characters")
        String description,
        List<DeckCardRequest> cards
) {}
