package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Pokemon card entity.
 */
@Entity
@DiscriminatorValue("POKEMON")
@Getter
@Setter
@NoArgsConstructor
public class PokemonCard extends Card {

    private int hp;

    @Enumerated(EnumType.STRING)
    private PokemonStage stage;

    private String evolvesFrom;

    private boolean ex;

    private boolean mega;

    private int retreatCost;

    private String weakness;

    private String resistance;
}
