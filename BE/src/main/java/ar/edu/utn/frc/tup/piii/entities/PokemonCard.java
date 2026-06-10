package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Entity class representing a Pokemon card.
 */
@Entity
@DiscriminatorValue("POKEMON")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class PokemonCard extends Card {

    /**
     * Health points of the Pokemon.
     */
    private Integer hp;

    /**
     * Evolution stage of the Pokemon.
     */
    @Enumerated(EnumType.STRING)
    private PokemonStage stage;

    /**
     * Energy type of the Pokemon (e.g. FIRE, WATER, GRASS).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "pokemon_type", columnDefinition = "varchar(20)")
    private EnergyType pokemonType;

    /**
     * Name of the Pokemon this card evolves from.
     */
    private String evolvesFrom;

    /**
     * Whether this is an EX card.
     */
    @Column(name = "is_ex")
    private Boolean isEx;

    /**
     * Whether this is a Mega Evolution card.
     */
    @Column(name = "is_mega")
    private Boolean isMega;

    /**
     * Retreat cost for this Pokemon.
     */
    private Integer retreatCost;

    /**
     * Type that has weakness against this Pokemon.
     */
    private String weakness;

    /**
     * Weakness multiplier (typically 2 in XY ruleset).
     */
    private Integer weaknessMult;

    /**
     * Type that has resistance against this Pokemon.
     */
    private String resistance;

    /**
     * Resistance value (typically -20 in XY ruleset).
     */
    private Integer resistanceValue;

    /**
     * List of attacks this Pokemon has.
     */
    @OneToMany(mappedBy = "pokemonCard", cascade = CascadeType.ALL, orphanRemoval = true)
    @Fetch(FetchMode.SUBSELECT)
    private List<Attack> attacks;

    /**
     * List of abilities this Pokemon has.
     */
    @OneToMany(mappedBy = "pokemonCard", cascade = CascadeType.ALL, orphanRemoval = true)
    @Fetch(FetchMode.SUBSELECT)
    private List<Ability> abilities;
}
