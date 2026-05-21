package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.external.CardMapper;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgApiClient;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgCardResponse;
import ar.edu.utn.frc.tup.piii.mappers.CardDtoMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.filter.CardQueryHandler;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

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
     * Mapper for converting entities to DTOs.
     */
    private final CardDtoMapper cardDtoMapper;

    /**
     * Card query handlers for search strategy.
     */
    private final List<CardQueryHandler> handlers;

    /**
     * Load cards from Pokemon TCG API for a specific set.
     * Skips cards that already exist in the database.
     *
     * @param setCode the set code to import (e.g., "xy1")
     */
    @Override
    @CacheEvict(value = {"cards", "cardsList"}, allEntries = true)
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
    @Cacheable(value = "cardsList", key = "#request != null ? #request : 'all'")
    public List<CardDTO> findAll(CardSearchRequest request) {
        List<Card> cards = resolveCards(request);
        return cardDtoMapper.toDTOList(cards);
    }

    private List<Card> resolveCards(CardSearchRequest request) {
        if (request == null) {
            return cardRepository.findAll();
        }

        return handlers.stream()
            .filter(handler -> handler.canHandle(request))
            .findFirst()
            .map(handler -> handler.execute(request))
            .orElseGet(cardRepository::findAll);
    }

    /**
     * Find a card by its UUID.
     *
     * @param id the card UUID
     * @return CardDTO
     * @throws GameNotFoundException if card not found
     */
    @Override
    @Cacheable(value = "cards", key = "#id")
    public CardDTO findById(UUID id) {
        return cardRepository.findById(id)
            .map(cardDtoMapper::toDTO)
            .orElseThrow(() -> new GameNotFoundException("Card not found: " + id));
    }
}
