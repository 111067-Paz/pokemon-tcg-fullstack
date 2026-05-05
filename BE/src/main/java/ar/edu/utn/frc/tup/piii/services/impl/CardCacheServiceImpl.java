package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Ability;
import ar.edu.utn.frc.tup.piii.entities.Attack;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.external.CardMapper;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgApiClient;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgCardResponse;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of card cache service operations.
 */
@Service
@AllArgsConstructor
@Slf4j
public class CardCacheServiceImpl implements CardCacheService {

    /**
     * Card repository for database access.
     */
    private final CardRepository cardRepository;

    /**
     * Pokemon TCG API client.
     */
    private final PokemonTcgApiClient pokemonTcgApiClient;

    /**
     * Mapper for converting API responses to entities.
     */
    private final CardMapper cardMapper;

    /**
     * Load cards from Pokemon TCG API for a specific set.
     * Skips cards that already exist in the database.
     *
     * @param setCode the set code to import (e.g., "xy1")
     */
    @Override
    public void loadCardsFromApi(String setCode) {
        List<PokemonTcgCardResponse> responses = pokemonTcgApiClient.getCardsBySet(setCode);
        int imported = 0;

        for (PokemonTcgCardResponse response : responses) {
            if (!cardRepository.existsByApiId(response.getId())) {
                Card entity = cardMapper.toEntity(response);
                cardRepository.save(entity);
                imported++;
            }
        }

        log.info("Imported {} new cards for set {}", imported, setCode);
    }

    /**
     * Find all cards, optionally filtered by search criteria.
     *
     * @param request the search request with optional filters
     * @return list of CardDTOs
     */
    @Override
    public List<CardDTO> findAll(CardSearchRequest request) {
        List<Card> cards;

        if (request == null) {
            cards = cardRepository.findAll();
        } else if (request.getSetCode() != null && !request.getSetCode().isBlank()) {
            cards = cardRepository.findBySetCode(request.getSetCode());
        } else if (request.getName() != null && !request.getName().isBlank()) {
            cards = cardRepository.findByNameContainingIgnoreCase(request.getName());
        } else if (request.getSupertype() != null) {
            cards = cardRepository.findBySupertype(request.getSupertype());
        } else {
            cards = cardRepository.findAll();
        }

        List<CardDTO> cardDTOs = new ArrayList<>();
        for (Card card : cards) {
            cardDTOs.add(toDTO(card));
        }

        return cardDTOs;
    }

    /**
     * Find a card by its UUID.
     *
     * @param id the card UUID
     * @return CardDTO
     * @throws GameNotFoundException if card not found
     */
    @Override
    public CardDTO findById(UUID id) {
        Card card = cardRepository.findById(id)
            .orElseThrow(() -> new GameNotFoundException("Card not found: " + id));
        return toDTO(card);
    }

    /**
     * Convert a Card entity to CardDTO.
     * Handles all three card types (Pokemon, Energy, Trainer).
     *
     * @param card the card entity
     * @return the CardDTO
     */
    private CardDTO toDTO(Card card) {
        if (card instanceof PokemonCard) {
            return toPokemonCardDTO((PokemonCard) card);
        } else if (card instanceof EnergyCard) {
            return toEnergyCardDTO((EnergyCard) card);
        } else if (card instanceof TrainerCard) {
            return toTrainerCardDTO((TrainerCard) card);
        } else {
            throw new IllegalArgumentException("Unknown card type: " + card.getClass().getSimpleName());
        }
    }

    /**
     * Convert a PokemonCard entity to CardDTO.
     *
     * @param pokemonCard the Pokemon card entity
     * @return the CardDTO
     */
    private CardDTO toPokemonCardDTO(PokemonCard pokemonCard) {
        List<AttackDTO> attackDTOs = new ArrayList<>();
        if (pokemonCard.getAttacks() != null) {
            for (Attack attack : pokemonCard.getAttacks()) {
                attackDTOs.add(toAttackDTO(attack));
            }
        }

        List<AbilityDTO> abilityDTOs = new ArrayList<>();
        if (pokemonCard.getAbilities() != null) {
            for (Ability ability : pokemonCard.getAbilities()) {
                abilityDTOs.add(toAbilityDTO(ability));
            }
        }

        return CardDTO.builder()
            .id(pokemonCard.getId())
            .apiId(pokemonCard.getApiId())
            .name(pokemonCard.getName())
            .supertype(pokemonCard.getSupertype())
            .subtypes(pokemonCard.getSubtypes())
            .imageUrlSmall(pokemonCard.getImageUrlSmall())
            .imageUrlLarge(pokemonCard.getImageUrlLarge())
            .setCode(pokemonCard.getSetCode())
            .setName(pokemonCard.getSetName())
            .hp(pokemonCard.getHp())
            .stage(pokemonCard.getStage())
            .evolvesFrom(pokemonCard.getEvolvesFrom())
            .isEx(pokemonCard.getIsEx())
            .isMega(pokemonCard.getIsMega())
            .retreatCost(pokemonCard.getRetreatCost())
            .weakness(pokemonCard.getWeakness())
            .resistance(pokemonCard.getResistance())
            .attacks(attackDTOs)
            .abilities(abilityDTOs)
            .build();
    }

    /**
     * Convert an EnergyCard entity to CardDTO.
     *
     * @param energyCard the energy card entity
     * @return the CardDTO
     */
    private CardDTO toEnergyCardDTO(EnergyCard energyCard) {
        return CardDTO.builder()
            .id(energyCard.getId())
            .apiId(energyCard.getApiId())
            .name(energyCard.getName())
            .supertype(energyCard.getSupertype())
            .subtypes(energyCard.getSubtypes())
            .imageUrlSmall(energyCard.getImageUrlSmall())
            .imageUrlLarge(energyCard.getImageUrlLarge())
            .setCode(energyCard.getSetCode())
            .setName(energyCard.getSetName())
            .energyType(energyCard.getEnergyType())
            .isBasic(energyCard.getIsBasic())
            .attacks(new ArrayList<>())
            .abilities(new ArrayList<>())
            .build();
    }

    /**
     * Convert a TrainerCard entity to CardDTO.
     *
     * @param trainerCard the trainer card entity
     * @return the CardDTO
     */
    private CardDTO toTrainerCardDTO(TrainerCard trainerCard) {
        return CardDTO.builder()
            .id(trainerCard.getId())
            .apiId(trainerCard.getApiId())
            .name(trainerCard.getName())
            .supertype(trainerCard.getSupertype())
            .subtypes(trainerCard.getSubtypes())
            .imageUrlSmall(trainerCard.getImageUrlSmall())
            .imageUrlLarge(trainerCard.getImageUrlLarge())
            .setCode(trainerCard.getSetCode())
            .setName(trainerCard.getSetName())
            .trainerSubtype(trainerCard.getTrainerSubtype())
            .effectText(trainerCard.getEffectText())
            .attacks(new ArrayList<>())
            .abilities(new ArrayList<>())
            .build();
    }

    /**
     * Convert an Attack entity to AttackDTO.
     *
     * @param attack the attack entity
     * @return the AttackDTO
     */
    private AttackDTO toAttackDTO(Attack attack) {
        return AttackDTO.builder()
            .id(attack.getId())
            .name(attack.getName())
            .baseDamage(attack.getBaseDamage())
            .energyCost(attack.getEnergyCost())
            .effectText(attack.getEffectText())
            .build();
    }

    /**
     * Convert an Ability entity to AbilityDTO.
     *
     * @param ability the ability entity
     * @return the AbilityDTO
     */
    private AbilityDTO toAbilityDTO(Ability ability) {
        return AbilityDTO.builder()
            .id(ability.getId())
            .name(ability.getName())
            .abilityType(ability.getAbilityType())
            .effectText(ability.getEffectText())
            .build();
    }
}
