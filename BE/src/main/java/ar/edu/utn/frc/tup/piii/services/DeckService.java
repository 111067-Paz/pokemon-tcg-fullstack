package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.User;

import java.util.List;

/**
 * Contrato del servicio de mazos — Member 2 (lucho).
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  INTEGRACIÓN OTROS MEMBERS                                      │
 * │                                                                 │
 * │  Member 3 (clari — DeckValidator):                             │
 * │    - getEntityById(deckId) → mazo con cartas para validar.     │
 * │    - markAsValid(deckId, true/false) → marcar resultado.        │
 * │                                                                 │
 * │  Member 4 (lucas — Match):                                     │
 * │    - getEntityById(deckId) → mazo al crear la partida.         │
 * │    - findValidDecksByOwner(ownerId) → mazos disponibles.        │
 * │                                                                 │
 * │  Member 5 (tomi — GameSetup):                                  │
 * │    - getEntityById(deckId) → expande List<DeckCard> en          │
 * │      60 objetos individuales para el ArrayDeque en juego.      │
 * └─────────────────────────────────────────────────────────────────┘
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

    /** Llamado por Member 3 (clari) al terminar la validación del mazo. */
    void markAsValid(Long deckId, boolean valid);

    /**
     * Retorna entidad JPA con cartas cargadas (JOIN FETCH — sin N+1).
     * Usado por Member 3, Member 4 y Member 5.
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
