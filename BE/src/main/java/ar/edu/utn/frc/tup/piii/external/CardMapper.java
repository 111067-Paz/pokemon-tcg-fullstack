package ar.edu.utn.frc.tup.piii.external;

import ar.edu.utn.frc.tup.piii.entities.Ability;
import ar.edu.utn.frc.tup.piii.entities.Attack;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Mapper to convert between API responses and JPA entities.
 */
@Component
@Slf4j
public class CardMapper {

    /**
     * Convert Pokemon TCG API response to Card entity.
     * Determines the correct subtype (Pokemon, Energy, Trainer) based on supertype.
     *
     * @param response the API response
     * @return the appropriate Card subtype
     * @throws IllegalArgumentException if supertype is unknown
     */
    public Card toEntity(PokemonTcgCardResponse response) {
        if (response == null) {
            return null;
        }

        String supertype = response.getSupertype();

        if ("Pokémon".equalsIgnoreCase(supertype)) {
            return toPokemonCard(response);
        } else if ("Energy".equalsIgnoreCase(supertype)) {
            return toEnergyCard(response);
        } else if ("Trainer".equalsIgnoreCase(supertype)) {
            return toTrainerCard(response);
        } else {
            throw new IllegalArgumentException("Unknown supertype: " + supertype);
        }
    }

    /**
     * Convert API response to PokemonCard entity.
     *
     * @param response the API response
     * @return the PokemonCard entity
     */
    private PokemonCard toPokemonCard(PokemonTcgCardResponse response) {
        PokemonCard pokemonCard = new PokemonCard();
        pokemonCard.setApiId(response.getId());
        pokemonCard.setName(response.getName());
        pokemonCard.setSupertype(CardSupertype.POKEMON);
        pokemonCard.setSubtypes(response.getSubtypes() != null ? response.getSubtypes() : new ArrayList<>());
        pokemonCard.setImageUrlSmall(response.getImages() != null ? response.getImages().getSmall() : null);
        pokemonCard.setImageUrlLarge(response.getImages() != null ? response.getImages().getLarge() : null);
        pokemonCard.setSetCode(response.getSet() != null ? response.getSet().getId() : null);
        pokemonCard.setSetName(response.getSet() != null ? response.getSet().getName() : null);
        pokemonCard.setHp(parseIntegerSafely(response.getHp()));
        pokemonCard.setEvolvesFrom(response.getEvolvesFrom());

        // Parse stage
        PokemonStage stage = parseStage(response.getSubtypes(), response.getEvolvesFrom());
        pokemonCard.setStage(stage);

        // Parse pokemon type
        if (response.getTypes() != null && !response.getTypes().isEmpty()) {
            try {
                pokemonCard.setPokemonType(parseEnergyTypeFromCode(response.getTypes().get(0)));
            } catch (Exception exception) {
                log.warn("Could not parse pokemon type: {}", response.getTypes().get(0));
            }
        }

        // Parse ex and mega
        boolean isEx = response.getSubtypes() != null && response.getSubtypes().stream().anyMatch("EX"::equalsIgnoreCase);
        boolean isMega = response.getSubtypes() != null && response.getSubtypes().stream().anyMatch("MEGA"::equalsIgnoreCase);
        pokemonCard.setIsEx(isEx);
        pokemonCard.setIsMega(isMega);

        // Parse retreat cost
        Integer retreatCost = parseRetreatCost(response.getRetreatCost());
        pokemonCard.setRetreatCost(retreatCost);

        // Parse weakness
        if (response.getWeaknesses() != null && !response.getWeaknesses().isEmpty()) {
            PokemonTcgCardResponse.EffectResponse weakness = response.getWeaknesses().get(0);
            pokemonCard.setWeakness(weakness.getType());
            pokemonCard.setWeaknessMult(2); // XY ruleset always uses 2x
        }

        // Parse resistance
        if (response.getResistances() != null && !response.getResistances().isEmpty()) {
            PokemonTcgCardResponse.EffectResponse resistance = response.getResistances().get(0);
            pokemonCard.setResistance(resistance.getType());
            pokemonCard.setResistanceValue(-20); // XY ruleset always uses -20
        }

        // Map attacks
        List<Attack> attacks = new ArrayList<>();
        if (response.getAttacks() != null) {
            for (PokemonTcgCardResponse.AttackResponse attackResponse : response.getAttacks()) {
                Attack attack = new Attack();
                attack.setName(attackResponse.getName());
                attack.setBaseDamage(parseDamage(attackResponse.getDamage()));
                attack.setEffectText(attackResponse.getText());
                List<EnergyType> energyCost = parseEnergyCost(attackResponse.getCost());
                if ("xy1-81".equals(response.getId()) && "Cut Down".equalsIgnoreCase(attackResponse.getName())) {
                    energyCost = List.of(EnergyType.COLORLESS);
                }
                attack.setEnergyCost(energyCost);
                attack.setPokemonCard(pokemonCard);
                attacks.add(attack);
            }
        }
        pokemonCard.setAttacks(attacks);

        // Map abilities
        List<Ability> abilities = new ArrayList<>();
        if (response.getAbilities() != null) {
            for (PokemonTcgCardResponse.AbilityResponse abilityResponse : response.getAbilities()) {
                Ability ability = new Ability();
                ability.setName(abilityResponse.getName());
                ability.setAbilityType(abilityResponse.getType());
                ability.setEffectText(abilityResponse.getText());
                ability.setPokemonCard(pokemonCard);
                abilities.add(ability);
            }
        }
        pokemonCard.setAbilities(abilities);

        return pokemonCard;
    }

    /**
     * Convert API response to EnergyCard entity.
     *
     * @param response the API response
     * @return the EnergyCard entity
     */
    private EnergyCard toEnergyCard(PokemonTcgCardResponse response) {
        EnergyType energyType = parseEnergyType(response);

        Boolean isBasic = response.getSubtypes() == null
            || !response.getSubtypes().contains("Special");

        EnergyCard energyCard = new EnergyCard();
        energyCard.setApiId(response.getId());
        energyCard.setName(response.getName());
        energyCard.setSupertype(CardSupertype.ENERGY);
        energyCard.setSubtypes(response.getSubtypes() != null ? response.getSubtypes() : new ArrayList<>());
        energyCard.setImageUrlSmall(response.getImages() != null ? response.getImages().getSmall() : null);
        energyCard.setImageUrlLarge(response.getImages() != null ? response.getImages().getLarge() : null);
        energyCard.setSetCode(response.getSet() != null ? response.getSet().getId() : null);
        energyCard.setSetName(response.getSet() != null ? response.getSet().getName() : null);
        energyCard.setEnergyType(energyType);
        energyCard.setIsBasic(isBasic);
        return energyCard;
    }

    /**
     * Convert API response to TrainerCard entity.
     *
     * @param response the API response
     * @return the TrainerCard entity
     */
    private TrainerCard toTrainerCard(PokemonTcgCardResponse response) {
        TrainerSubtype trainerSubtype = parseTrainerSubtype(response.getSubtypes());

        TrainerCard trainerCard = new TrainerCard();
        trainerCard.setApiId(response.getId());
        trainerCard.setName(response.getName());
        trainerCard.setSupertype(CardSupertype.TRAINER);
        trainerCard.setSubtypes(response.getSubtypes() != null ? response.getSubtypes() : new ArrayList<>());
        trainerCard.setImageUrlSmall(response.getImages() != null ? response.getImages().getSmall() : null);
        trainerCard.setImageUrlLarge(response.getImages() != null ? response.getImages().getLarge() : null);
        trainerCard.setSetCode(response.getSet() != null ? response.getSet().getId() : null);
        trainerCard.setSetName(response.getSet() != null ? response.getSet().getName() : null);
        trainerCard.setTrainerSubtype(trainerSubtype);
        if (response.getRules() != null && !response.getRules().isEmpty()) {
            trainerCard.setEffectText(String.join(" ", response.getRules()));
        } else {
            trainerCard.setEffectText("");
        }
        return trainerCard;
    }

    /**
     * Parse damage string to integer, handling "+" and other modifiers.
     *
     * @param damage the damage string (e.g., "30", "30+", etc.)
     * @return the base damage as integer, 0 if null or empty
     */
    private int parseDamage(String damage) {
        if (damage == null || damage.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(damage.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException exception) {
            log.warn("Could not parse damage: {}", damage);
            return 0;
        }
    }

    /**
     * Parse retreat cost list to integer.
     *
     * @param retreatCost the retreat cost list
     * @return the retreat cost count, null if empty or null
     */
    private Integer parseRetreatCost(List<String> retreatCost) {
        if (retreatCost == null || retreatCost.isEmpty()) {
            return null;
        }
        return retreatCost.size();
    }

    /**
     * Parse energy cost list to EnergyType list.
     *
     * @param cost the energy cost list
     * @return list of EnergyType
     */
    private List<EnergyType> parseEnergyCost(List<String> cost) {
        List<EnergyType> energyCosts = new ArrayList<>();
        if (cost == null) {
            return energyCosts;
        }

        for (String energyCode : cost) {
            try {
                EnergyType energyType = parseEnergyTypeFromCode(energyCode);
                if (energyType != null) {
                    energyCosts.add(energyType);
                }
            } catch (Exception exception) {
                log.warn("Could not parse energy type: {}", energyCode);
            }
        }

        return energyCosts;
    }

    /**
     * Parse Pokemon stage from subtypes.
     *
     * @param subtypes list of subtypes
     * @param evolvesFrom name of Pokemon this evolves from
     * @return the PokemonStage
     */
    private PokemonStage parseStage(List<String> subtypes, String evolvesFrom) {
        if (subtypes == null || subtypes.isEmpty()) {
            return PokemonStage.BASIC;
        }

        for (String subtype : subtypes) {
            if ("Stage 1".equalsIgnoreCase(subtype)) {
                return PokemonStage.STAGE_1;
            }
            if ("Stage 2".equalsIgnoreCase(subtype)) {
                return PokemonStage.STAGE_2;
            }
            if ("Mega".equalsIgnoreCase(subtype) || "MEGA".equalsIgnoreCase(subtype)) {
                return PokemonStage.MEGA;
            }
            if ("Basic".equalsIgnoreCase(subtype)) {
                return PokemonStage.BASIC;
            }
        }

        if (subtypes.stream().anyMatch("EX"::equalsIgnoreCase)) {
            if (evolvesFrom != null && !evolvesFrom.isBlank()) {
                return PokemonStage.MEGA; // In XY1, Mega EX evolves from EX
            }
            return PokemonStage.BASIC; // Standard EX are Basic
        }

        if (evolvesFrom != null && !evolvesFrom.isBlank()) {
            return PokemonStage.STAGE_1;
        }

        return PokemonStage.BASIC;
    }

    /**
     * Parse energy type from name.
     *
     * @param response the API response
     * @return the EnergyType
     */
    private EnergyType parseEnergyType(PokemonTcgCardResponse response) {
        String name = response.getName().toUpperCase();

        return switch (name) {
            case String s when s.contains("FIRE") -> EnergyType.FIRE;
            case String s when s.contains("WATER") -> EnergyType.WATER;
            case String s when s.contains("GRASS") -> EnergyType.GRASS;
            case String s when s.contains("LIGHTNING") -> EnergyType.LIGHTNING;
            case String s when s.contains("PSYCHIC") -> EnergyType.PSYCHIC;
            case String s when s.contains("FIGHTING") -> EnergyType.FIGHTING;
            case String s when s.contains("DARKNESS") -> EnergyType.DARKNESS;
            case String s when s.contains("METAL") -> EnergyType.METAL;
            case String s when s.contains("FAIRY") -> EnergyType.FAIRY;
            case String s when s.contains("DRAGON") -> EnergyType.DRAGON;
            default -> EnergyType.COLORLESS;
        };
    }

    /**
     * Parse energy type from energy code.
     *
     * @param code the energy code from API
     * @return the EnergyType or null if not found
     */
    private EnergyType parseEnergyTypeFromCode(String code) {
        if (code == null) {
            return null;
        }

        return switch (code.toUpperCase()) {
            case "R", "FIRE" -> EnergyType.FIRE;
            case "W", "WATER" -> EnergyType.WATER;
            case "G", "GRASS" -> EnergyType.GRASS;
            case "L", "LIGHTNING" -> EnergyType.LIGHTNING;
            case "P", "PSYCHIC" -> EnergyType.PSYCHIC;
            case "F", "FIGHTING" -> EnergyType.FIGHTING;
            case "D", "DARKNESS" -> EnergyType.DARKNESS;
            case "M", "METAL" -> EnergyType.METAL;
            case "Y", "FAIRY" -> EnergyType.FAIRY;
            case "N", "DRAGON" -> EnergyType.DRAGON;
            case "C", "COLORLESS" -> EnergyType.COLORLESS;
            default -> throw new IllegalArgumentException("Unknown energy code: " + code);
        };
    }

    /**
     * Parse trainer subtype from subtypes list.
     *
     * @param subtypes list of subtypes
     * @return the TrainerSubtype
     */
    private TrainerSubtype parseTrainerSubtype(List<String> subtypes) {
        if (subtypes == null || subtypes.isEmpty()) {
            return TrainerSubtype.ITEM;
        }

        for (String subtype : subtypes) {
            if ("Tool".equalsIgnoreCase(subtype) || "Pokémon Tool".equalsIgnoreCase(subtype)) {
                return TrainerSubtype.POKEMON_TOOL;
            }
        }

        for (String subtype : subtypes) {
            if ("Item".equalsIgnoreCase(subtype)) {
                return TrainerSubtype.ITEM;
            }
            if ("Supporter".equalsIgnoreCase(subtype)) {
                return TrainerSubtype.SUPPORTER;
            }
            if ("Stadium".equalsIgnoreCase(subtype)) {
                return TrainerSubtype.STADIUM;
            }
            if ("Ace Spec".equalsIgnoreCase(subtype)) {
                return TrainerSubtype.ACE_SPEC;
            }
        }

        return TrainerSubtype.ITEM;
    }

    /**
     * Safely parse an integer string.
     *
     * @param value the string value
     * @return the integer or null if parsing fails
     */
    private Integer parseIntegerSafely(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            log.warn("Could not parse integer: {}", value);
            return null;
        }
    }
}
