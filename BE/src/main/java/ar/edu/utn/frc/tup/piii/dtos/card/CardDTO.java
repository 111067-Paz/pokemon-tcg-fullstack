package ar.edu.utn.frc.tup.piii.dtos.card;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * DTO representing a Pokemon TCG card.
 * Supports Pokemon, Energy, and Trainer card types.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardDTO {

    /**
     * Unique identifier for the card.
     */
    private UUID id;

    /**
     * Unique identifier from Pokemon TCG API.
     */
    private String apiId;

    /**
     * Name of the card.
     */
    private String name;

    /**
     * Supertype of the card (Pokemon, Energy, Trainer).
     */
    private CardSupertype supertype;

    /**
     * List of subtypes for this card.
     */
    private List<String> subtypes;

    /**
     * URL to small card image.
     */
    private String imageUrlSmall;

    /**
     * URL to large card image.
     */
    private String imageUrlLarge;

    /**
     * Set code this card belongs to.
     */
    private String setCode;

    /**
     * Name of the set this card belongs to.
     */
    private String setName;

    // ===== Pokemon Card Fields =====

    /**
     * Health points of the Pokemon.
     */
    private Integer hp;

    /**
     * Evolution stage of the Pokemon.
     */
    private PokemonStage stage;

    /**
     * Energy type of the Pokemon (e.g. FIRE, WATER, GRASS).
     */
    private EnergyType pokemonType;

    /**
     * Name of the Pokemon this card evolves from.
     */
    private String evolvesFrom;

    /**
     * Whether this is an EX card.
     */
    private Boolean isEx;

    /**
     * Whether this is a Mega Evolution card.
     */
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
     * Resistance value (typically -20 in XY ruleset).
     */
    private String resistance;

    /**
     * Resistance value numeric (typically -20 in XY ruleset).
     */
    private Integer resistanceValue;

    /**
     * List of attacks this Pokemon has.
     */
    private List<AttackDTO> attacks;

    /**
     * List of abilities this Pokemon has.
     */
    private List<AbilityDTO> abilities;

    // ===== Energy Card Fields =====

    /**
     * Type of energy for this card.
     */
    private EnergyType energyType;

    /**
     * Whether this is a basic energy card.
     */
    private Boolean isBasic;

    // ===== Trainer Card Fields =====

    /**
     * Subtype of the Trainer card.
     */
    private TrainerSubtype trainerSubtype;

    /**
     * Effect text describing what this card does.
     */
    private String effectText;
}
