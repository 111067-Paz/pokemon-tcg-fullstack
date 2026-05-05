package ar.edu.utn.frc.tup.piii.services.impl;
import ar.edu.utn.frc.tup.piii.exception.DeckAccessDeniedException;
import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exception.CardNotInDeckException;
import ar.edu.utn.frc.tup.piii.exception.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.mapper.DeckMapper;
import ar.edu.utn.frc.tup.piii.repositories.DeckCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * Implementación de DeckService — Member 2 (lucho).
 */
@Service
@Transactional(readOnly = true)
public class DeckServiceImpl implements DeckService {

    private final DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final DeckMapper deckMapper;
    private final UserService        userService;

    public DeckServiceImpl(DeckRepository deckRepository,
                           DeckCardRepository deckCardRepository,
                           DeckMapper deckMapper,
                           UserService userService) {
        this.deckRepository     = deckRepository;
        this.deckCardRepository = deckCardRepository;
        this.deckMapper         = deckMapper;
        this.userService        = userService;
    }

    // ── CREATE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public DeckResponse create(Long ownerId, DeckRequest request) {
        User owner = userService.getEntityById(ownerId);
        Deck deck  = new Deck(request.name(), request.description(), owner);
        Deck saved = deckRepository.save(deck);

        if (request.cards() != null && !request.cards().isEmpty()) {
            for (DeckCardRequest cardReq : request.cards()) {
                DeckCard dc = new DeckCard(
                        saved,
                        cardReq.cardApiId(),
                        cardReq.cardName(),
                        cardReq.quantity()
                );
                saved.getCards().add(deckCardRepository.save(dc));
            }
        }

        return deckMapper.toResponse(saved);
    }

    // ── READ ─────────────────────────────────────────────────────────

    @Override
    public DeckResponse findById(Long deckId) {
        return deckMapper.toResponse(
                deckRepository.findByIdWithCards(deckId)
                        .orElseThrow(() -> new DeckNotFoundException(deckId))
        );
    }

    @Override
    public DeckResponse findByIdForOwner(Long deckId, Long ownerId) {
        Deck deck = deckRepository.findByIdWithCards(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
        verifyOwnership(deck, ownerId);
        return deckMapper.toResponse(deck);
    }

    @Override
    public List<DeckSummaryDTO> findAllByOwner(Long ownerId) {
        User owner = userService.getEntityById(ownerId);
        return deckRepository.findByOwner(owner)
                .stream()
                .map(deckMapper::toSummary)
                .toList();
    }

    @Override
    public List<DeckSummaryDTO> findValidDecksByOwner(Long ownerId) {
        User owner = userService.getEntityById(ownerId);
        return deckRepository.findByOwnerAndIsValidTrue(owner)
                .stream()
                .map(deckMapper::toSummary)
                .toList();
    }

    // ── UPDATE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public DeckResponse update(Long deckId, Long ownerId, DeckRequest request) {
        Deck deck = deckRepository.findByIdWithCards(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
        verifyOwnership(deck, ownerId);

        if (request.name() != null && !request.name().isBlank()) {
            deck.setName(request.name());
        }
        if (request.description() != null) {
            deck.setDescription(request.description());
        }

        if (request.cards() != null) {
            deckCardRepository.deleteAllByDeck(deck);
            deck.getCards().clear();

            for (DeckCardRequest cardReq : request.cards()) {
                DeckCard dc = new DeckCard(
                        deck,
                        cardReq.cardApiId(),
                        cardReq.cardName(),
                        cardReq.quantity()
                );
                deck.getCards().add(deckCardRepository.save(dc));
            }
            deck.setValid(false);
        }

        return deckMapper.toResponse(deckRepository.save(deck));
    }

    // ── ADD / REMOVE CARD ────────────────────────────────────────────

    @Override
    @Transactional
    public DeckResponse addCard(Long deckId, Long ownerId, AddCardRequest request) {
        Deck deck = deckRepository.findByIdWithCards(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
        verifyOwnership(deck, ownerId);

        deckCardRepository.findByDeckAndCardApiId(deck, request.cardApiId())
                .ifPresentOrElse(
                        existing -> existing.setQuantity(existing.getQuantity() + request.quantity()),
                        () -> deck.getCards().add(deckCardRepository.save(
                                new DeckCard(deck, request.cardApiId(), request.cardName(), request.quantity())
                        ))
                );

        deck.setValid(false);
        return deckMapper.toResponse(deckRepository.save(deck));
    }

    @Override
    @Transactional
    public DeckResponse removeCard(Long deckId, Long ownerId, String cardApiId) {
        Deck deck = deckRepository.findByIdWithCards(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
        verifyOwnership(deck, ownerId);

        DeckCard deckCard = deckCardRepository.findByDeckAndCardApiId(deck, cardApiId)
                .orElseThrow(() -> new CardNotInDeckException(cardApiId, deckId));

        deck.getCards().remove(deckCard);
        deckCardRepository.delete(deckCard);
        deck.setValid(false);

        return deckMapper.toResponse(deckRepository.save(deck));
    }

    // ── DELETE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public void delete(Long deckId, Long ownerId) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
        verifyOwnership(deck, ownerId);
        deckRepository.delete(deck);
    }

    // ── HELPERS PARA OTROS MEMBERS ───────────────────────────────────

    @Override
    @Transactional
    public void markAsValid(Long deckId, boolean valid) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
        deck.setValid(valid);
        deckRepository.save(deck);
    }

    @Override
    public Deck getEntityById(Long deckId) {
        return deckRepository.findByIdWithCards(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
    }

    // ── PRIVATE ──────────────────────────────────────────────────────

    private void verifyOwnership(Deck deck, Long ownerId) {
        // Objects.equals maneja null de forma segura
        if (!Objects.equals(deck.getOwner().getId(), ownerId)) {
            throw new DeckAccessDeniedException(deck.getId());
        }
    }
}
