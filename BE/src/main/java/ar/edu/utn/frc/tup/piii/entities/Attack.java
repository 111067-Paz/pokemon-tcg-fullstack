package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity class representing an attack from a Pokemon card.
 */
@Entity
@Table(name = "attacks")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attack {

    /**
     * Unique identifier for the attack.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Name of the attack.
     */
    @Column(nullable = false)
    private String name;

    /**
     * Base damage dealt by this attack.
     */
    private Integer baseDamage;

    /**
     * Effect text describing what this attack does.
     */
    @Column(columnDefinition = "TEXT")
    private String effectText;

    /**
     * Energy types required to use this attack.
     */
    @ElementCollection
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "attack_energy_costs",
            joinColumns = @JoinColumn(name = "attack_id"))
    @Column(name = "energy_type")
    @Fetch(FetchMode.SUBSELECT)
    private List<EnergyType> energyCost;

    /**
     * Pokemon card this attack belongs to.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pokemon_card_id", nullable = false)
    private PokemonCard pokemonCard;

    /**
     * Initialize energyCost as empty list if null.
     */
    public Attack(String name, Integer baseDamage, String effectText, PokemonCard pokemonCard) {
        this.name = name;
        this.baseDamage = baseDamage;
        this.effectText = effectText;
        this.pokemonCard = pokemonCard;
        this.energyCost = new ArrayList<>();
    }
}
