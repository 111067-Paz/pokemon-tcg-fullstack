package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.User;

import java.util.List;

/**
 * Service contract for managing player decks and their cards.
 */
public interface DeckService {

    DeckResponse create(Long ownerId, DeckRequest request);

    DeckResponse findById(Long deckId);

    DeckResponse findByIdForOwner(Long deckId, Long ownerId);

    List<DeckSummaryDTO> findAllByOwner(Long ownerId);

    List<DeckSummaryDTO> findValidDecksByOwner(Long ownerId);

    DeckResponse update(Long deckId, Long ownerId, DeckRequest request);

    DeckResponse addCard(Long deckId, Long ownerId, AddCardRequest request);

    DeckResponse removeCard(Long deckId, Long ownerId, String cardApiId);

    void delete(Long deckId, Long ownerId);

    /** Updates the deck validity flag after deck validation completes. */
    void markAsValid(Long deckId, boolean valid);

    /**
     * Returns the JPA entity with its cards eagerly loaded via JOIN FETCH (avoiding N+1 queries).
     * Intended for internal use by deck validation, match creation, and game setup services.
     */
    Deck getEntityById(Long deckId);

    /**
     * Creates a default starter deck for a newly registered user.
     * Excludes ACE_SPEC cards (which are removed from the project anyway).
     *
     * @param user the newly created user
     */
    void createDefaultDeckForUser(User user);
}
