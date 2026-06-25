package ar.edu.utn.frc.tup.piii.dtos.card;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing an ability from a Pokemon card.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AbilityDTO {

    /**
     * Unique identifier for the ability.
     */
    private Long id;

    /**
     * Name of the ability.
     */
    private String name;

    /**
     * Type of the ability.
     */
    private String abilityType;

    /**
     * Effect text describing what this ability does.
     */
    private String effectText;

    /**
     * Whether this ability is optional and manually triggered by the player (e.g. contains "you may").
     */
    private Boolean optional;
}
