package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;

import java.util.List;

/**
 * Contrato del servicio de mazos — Member 2 (lucho).
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  NOTA PARA OTROS MEMBERS                                        │
 * │                                                                 │
 * │  Member 3 (clari — DeckValidator):                             │
 * │    - getEntityById(deckId) para obtener el mazo con cartas.    │
 * │    - markAsValid(deckId, true/false) al terminar validación.   │
 * │                                                                 │
 * │  Member 4 (lucas — Match):                                     │
 * │    - getEntityById(deckId) para resolver el mazo al crear      │
 * │      una partida.                                               │
 * │                                                                 │
 * │  Member 5 (tomi — GameSetup):                                  │
 * │    - getEntityById(deckId) para expandir las cartas en memoria.│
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

    /**
     * Marca el mazo como válido/inválido.
     * Llamado por: Member 3 (clari — DeckValidatorService).
     */
    void markAsValid(Long deckId, boolean valid);

    /**
     * Retorna la entidad JPA completa con cartas cargadas (JOIN FETCH).
     * Usado por: Member 3, Member 4 y Member 5.
     */
    Deck getEntityById(Long deckId);
}
