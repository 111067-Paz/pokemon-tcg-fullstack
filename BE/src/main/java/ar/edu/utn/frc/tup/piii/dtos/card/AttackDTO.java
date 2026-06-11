package ar.edu.utn.frc.tup.piii.dtos.card;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO representing an attack from a Pokemon card.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttackDTO {

    /**
     * Unique identifier for the attack.
     */
    private Long id;

    /**
     * Name of the attack.
     */
    private String name;

    /**
     * Base damage dealt by this attack.
     */
    private Integer baseDamage;

    /**
     * Energy types required to use this attack.
     */
    private List<EnergyType> energyCost;

    /**
     * Effect text describing what this attack does.
     */
    private String effectText;
}
