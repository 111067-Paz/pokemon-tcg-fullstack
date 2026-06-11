package ar.edu.utn.frc.tup.piii.dtos.card;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for card search requests with optional filters.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardSearchRequest {

    /**
     * Set code to filter by.
     */
    @Size(max = 10, message = "Set code must not exceed 10 characters")
    private String setCode;

    /**
     * Card name to filter by (case-insensitive).
     */
    @Size(max = 50, message = "Search name must not exceed 50 characters")
    private String name;

    /**
     * Supertype to filter by.
     */
    private CardSupertype supertype;

    /**
     * Energy type to filter by (for Energy cards).
     */
    private EnergyType energyType;

    /**
     * Evolution stage to filter by (for Pokemon cards).
     */
    private PokemonStage stage;
}
