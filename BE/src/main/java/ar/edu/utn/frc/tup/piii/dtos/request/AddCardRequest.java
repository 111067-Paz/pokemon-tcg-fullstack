package ar.edu.utn.frc.tup.piii.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Request DTO used to add or update a single card quantity in an existing deck.
 */
public record AddCardRequest(
        @NotBlank(message = "Card API ID cannot be blank")
        String cardApiId,
        String cardName,
        @Positive(message = "Quantity must be positive")
        int quantity
) {}
