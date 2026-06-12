package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;

import java.util.List;
import java.util.UUID;

/**
 * Service interface for card cache operations.
 */
public interface CardCacheService {

    boolean isCacheEmpty();

    /**
     * Check if the card cache database for a specific set is incomplete.
     *
     * @param setCode the set code to check
     * @param expectedCount the expected card count
     * @return true if the set is incomplete, false otherwise
     */
    boolean isSetIncomplete(String setCode, int expectedCount);

    /**
     * Load cards from Pokemon TCG API for a specific set.
     *
     * @param setCode the set code to import (e.g., "xy1")
     */
    void loadCardsFromApi(String setCode);

    /**
     * Find all cards, optionally filtered by search criteria.
     *
     * @param request the search request with optional filters
     * @return list of CardDTOs
     */
    List<CardDTO> findAll(CardSearchRequest request);

    /**
     * Find a card by its UUID.
     *
     * @param id the card UUID
     * @return CardDTO
     */
    CardDTO findById(UUID id);
}
