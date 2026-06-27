package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.entities.Ability;
import ar.edu.utn.frc.tup.piii.entities.Attack;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Component
public class CardDtoMapper {

    public CardDTO toDTO(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null");
        }

        // Default branch kept because Card is not sealed here.
        return switch (card) {
            case PokemonCard pokemon -> toPokemonCardDTO(pokemon);
            case EnergyCard energy -> toEnergyCardDTO(energy);
            case TrainerCard trainer -> toTrainerCardDTO(trainer);
            default -> throw new IllegalArgumentException("Unknown card type: " + card.getClass().getSimpleName());
        };
    }

    public List<CardDTO> toDTOList(List<Card> cards) {
        if (cards == null) {
            return new ArrayList<>();
        }

        return cards.stream()
            .map(this::toDTO)
            .toList();
    }

    private CardDTO toPokemonCardDTO(PokemonCard pokemon) {
        return createBaseBuilder(pokemon)
            .hp(pokemon.getHp())
            .stage(pokemon.getStage())
            .pokemonType(pokemon.getPokemonType())
            .evolvesFrom(pokemon.getEvolvesFrom())
            .isEx(pokemon.getIsEx())
            .isMega(pokemon.getIsMega())
            .retreatCost(pokemon.getRetreatCost())
            .weakness(pokemon.getWeakness())
            .weaknessMult(pokemon.getWeaknessMult())
            .resistance(pokemon.getResistance())
            .resistanceValue(pokemon.getResistanceValue())
            .attacks(mapList(pokemon.getAttacks(), this::toAttackDTO))
            .abilities(mapList(pokemon.getAbilities(), this::toAbilityDTO))
            .build();
    }

    private CardDTO toEnergyCardDTO(EnergyCard energy) {
        return createBaseBuilder(energy)
            .energyType(energy.getEnergyType())
            .isBasic(energy.getIsBasic())
            .attacks(new ArrayList<>())
            .abilities(new ArrayList<>())
            .build();
    }

    private CardDTO toTrainerCardDTO(TrainerCard trainer) {
        return createBaseBuilder(trainer)
            .trainerSubtype(trainer.getTrainerSubtype())
            .effectText(trainer.getEffectText())
            .attacks(new ArrayList<>())
            .abilities(new ArrayList<>())
            .build();
    }

    private AttackDTO toAttackDTO(Attack attack) {
        return AttackDTO.builder()
            .id(attack.getId())
            .name(attack.getName())
            .baseDamage(attack.getBaseDamage())
            .energyCost(attack.getEnergyCost())
            .effectText(attack.getEffectText())
            .build();
    }

    private AbilityDTO toAbilityDTO(Ability ability) {
        String effectText = ability.getEffectText();
        boolean isOptional = effectText != null && effectText.toLowerCase().contains("you may");
        return AbilityDTO.builder()
            .id(ability.getId())
            .name(ability.getName())
            .abilityType(ability.getAbilityType())
            .effectText(effectText)
            .optional(isOptional)
            .build();
    }

    private CardDTO.CardDTOBuilder createBaseBuilder(Card card) {
        return CardDTO.builder()
            .id(card.getId())
            .apiId(card.getApiId())
            .name(card.getName())
            .supertype(card.getSupertype())
            .subtypes(card.getSubtypes())
            .imageUrlSmall(card.getImageUrlSmall())
            .imageUrlLarge(card.getImageUrlLarge())
            .setCode(card.getSetCode())
            .setName(card.getSetName());
    }

    private <T, R> List<R> mapList(List<T> source, Function<T, R> mapperFunction) {
        if (source == null) {
            return new ArrayList<>();
        }

        return source.stream()
            .map(mapperFunction)
            .toList();
    }
}
