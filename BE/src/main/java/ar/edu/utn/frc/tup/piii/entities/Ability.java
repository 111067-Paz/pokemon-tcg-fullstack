package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity class representing an ability from a Pokemon card.
 */
@Entity
@Table(name = "abilities")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ability {

    /**
     * Unique identifier for the ability.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Name of the ability.
     */
    @Column(nullable = false)
    private String name;

    /**
     * Type of the ability.
     */
    private String abilityType;

    /**
     * Effect text describing what this ability does.
     */
    @Column(columnDefinition = "TEXT")
    private String effectText;

    /**
     * Pokemon card this ability belongs to.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pokemon_card_id", nullable = false)
    private PokemonCard pokemonCard;

    /**
     * Constructor without id.
     */
    public Ability(String name, String abilityType, String effectText, PokemonCard pokemonCard) {
        this.name = name;
        this.abilityType = abilityType;
        this.effectText = effectText;
        this.pokemonCard = pokemonCard;
    }
}
