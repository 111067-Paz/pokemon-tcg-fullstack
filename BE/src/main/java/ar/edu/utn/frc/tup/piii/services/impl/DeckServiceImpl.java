package ar.edu.utn.frc.tup.piii.services.impl;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.exceptions.DeckAccessDeniedException;
import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.exceptions.CardNotInDeckException;
import ar.edu.utn.frc.tup.piii.exceptions.CardNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.springframework.context.annotation.Lazy;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link DeckService}.
 */
@Service
@Transactional(readOnly = true)
public class DeckServiceImpl implements DeckService {

    private final DeckRepository      deckRepository;
    private final DeckCardRepository  deckCardRepository;
    private final CardRepository      cardRepository;
    private final DeckMapper          deckMapper;
    private final UserService         userService;

    public DeckServiceImpl(DeckRepository deckRepository,
                           DeckCardRepository deckCardRepository,
                           CardRepository cardRepository,
                           DeckMapper deckMapper,
                           @Lazy UserService userService) {
        this.deckRepository     = deckRepository;
        this.deckCardRepository = deckCardRepository;
        this.cardRepository     = cardRepository;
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
            List<String> apiIds = request.cards().stream()
                    .map(DeckCardRequest::cardApiId)
                    .toList();
            List<Card> resolvedCards = resolveCards(apiIds);

            Map<String, Card> cardMap = new HashMap<>();
            resolvedCards.forEach(c -> {
                cardMap.put(c.getApiId(), c);
                cardMap.put(c.getId().toString(), c);
            });

            List<DeckCard> deckCardsToSave = new ArrayList<>();
            for (DeckCardRequest cardReq : request.cards()) {
                Card card = cardMap.get(cardReq.cardApiId());
                if (card == null) {
                    throw new CardNotFoundException(cardReq.cardApiId());
                }
                DeckCard dc = saved.addCard(card, cardReq.quantity());
                deckCardsToSave.add(dc);
            }
            deckCardRepository.saveAll(deckCardsToSave);
        }

        return deckMapper.toResponse(saved);
    }

    // ── READ ─────────────────────────────────────────────────────────

    @Override
    public DeckResponse findById(Long deckId) {
        return deckMapper.toResponse(getDeckOrThrow(deckId));
    }

    @Override
    public DeckResponse findByIdForOwner(Long deckId, Long ownerId) {
        Deck deck = getDeckOrThrow(deckId);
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
        Deck deck = getDeckOrThrow(deckId);
        verifyOwnership(deck, ownerId);

        if (request.name() != null && !request.name().isBlank()) {
            deck.setName(request.name());
        }
        if (request.description() != null) {
            deck.setDescription(request.description());
        }
        if (request.cards() != null) {
            // Map request cardApiId to quantity
            Map<String, Integer> requestQuantities = new HashMap<>();
            request.cards().forEach(c -> requestQuantities.put(c.cardApiId(), c.quantity()));

            List<String> apiIds = request.cards().stream()
                    .map(DeckCardRequest::cardApiId)
                    .toList();
            List<Card> resolvedCards = resolveCards(apiIds);

            Map<String, Card> cardMap = new HashMap<>();
            resolvedCards.forEach(c -> {
                cardMap.put(c.getApiId(), c);
                cardMap.put(c.getId().toString(), c);
            });

            // Incremental update of existing DeckCards to avoid unique constraint and row mismatch issues
            List<DeckCard> toRemove = new ArrayList<>();
            for (DeckCard existingDc : new ArrayList<>(deck.getCards())) {
                String existingApiId = existingDc.getCard() != null ? existingDc.getCard().getApiId() : existingDc.getCardApiId();
                String existingUuid = existingDc.getCard() != null ? existingDc.getCard().getId().toString() : "";

                String matchedKey = null;
                if (requestQuantities.containsKey(existingApiId)) {
                    matchedKey = existingApiId;
                } else if (requestQuantities.containsKey(existingUuid)) {
                    matchedKey = existingUuid;
                }

                if (matchedKey != null) {
                    // Update quantity of existing card relationship
                    existingDc.setQuantity(requestQuantities.get(matchedKey));
                    requestQuantities.remove(matchedKey); // Remove so we don't add it as new card
                } else {
                    // Mark relationship for removal
                    toRemove.add(existingDc);
                }
            }

            // Remove relationships that are no longer present
            for (DeckCard dc : toRemove) {
                deck.getCards().remove(dc);
                dc.setDeck(null);
                deckCardRepository.delete(dc);
            }
            deckCardRepository.flush(); // Force DELETEs to run before any inserts or updates

            // Insert only newly added card relationships
            for (Map.Entry<String, Integer> entry : requestQuantities.entrySet()) {
                Card card = cardMap.get(entry.getKey());
                if (card == null) {
                    throw new CardNotFoundException(entry.getKey());
                }
                deck.addCard(card, entry.getValue());
            }

            // Modifying cards invalidates the deck until DeckValidatorService re-validates it
            deck.setValid(false);
        }
        return deckMapper.toResponse(deckRepository.save(deck));
    }

    // ── ADD / REMOVE CARD ────────────────────────────────────────────

    @Override
    @Transactional
    public DeckResponse addCard(Long deckId, Long ownerId, AddCardRequest request) {
        Deck deck = getDeckOrThrow(deckId);
        verifyOwnership(deck, ownerId);

        deckCardRepository.findByDeckAndCard_ApiId(deck, request.cardApiId())
                .ifPresentOrElse(
                        existing -> existing.setQuantity(existing.getQuantity() + request.quantity()),
                        () -> {
                            Card card = resolveCard(request.cardApiId());
                            DeckCard newDc = deck.addCard(card, request.quantity());
                            deckCardRepository.save(newDc);
                        }
                );

        deck.setValid(false);
        return deckMapper.toResponse(deckRepository.save(deck));
    }

    @Override
    @Transactional
    public DeckResponse removeCard(Long deckId, Long ownerId, String cardApiId) {
        Deck deck = getDeckOrThrow(deckId);
        verifyOwnership(deck, ownerId);

        DeckCard deckCard = deckCardRepository.findByDeckAndCard_ApiId(deck, cardApiId)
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

    // ── INTERNAL SERVICE HELPERS ─────────────────────────────────────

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

    @Override
    @Transactional
    public void createDefaultDeckForUser(User user) {
        List<Card> allCards = cardRepository.findAll();
        if (allCards.isEmpty()) {
            return; // No cards in database, skip default deck creation (useful in tests)
        }

        // Find Basic Pokemon
        List<Card> basicPokemons = allCards.stream()
                .filter(c -> c instanceof PokemonCard pc
                        && pc.getStage() == PokemonStage.BASIC)
                .toList();

        // Find Basic Energy
        List<Card> basicEnergies = allCards.stream()
                .filter(c -> c instanceof EnergyCard ec
                        && Boolean.TRUE.equals(ec.getIsBasic()))
                .toList();

        // Find Trainers
        List<Card> trainers = allCards.stream()
                .filter(c -> c instanceof TrainerCard)
                .toList();

        if (basicPokemons.isEmpty() || basicEnergies.isEmpty()) {
            return; // Can't form a valid deck, skip
        }

        // Create a default deck named "Base Deck"
        Deck deck = new Deck("Base Deck", "Default starter deck", user);
        deck.setValid(true);
        Deck savedDeck = deckRepository.save(deck);

        List<DeckCard> deckCards = new ArrayList<>();
        int currentCount = 0;

        // 1. Add basic pokemons (4 copies of each up to 16 cards)
        for (Card pokemon : basicPokemons) {
            if (currentCount >= 16) break;
            int qty = Math.min(4, 60 - currentCount);
            deckCards.add(savedDeck.addCard(pokemon, qty));
            currentCount += qty;
        }

        // 2. Add trainers (4 copies of each up to 16 cards)
        for (Card trainer : trainers) {
            if (currentCount >= 32) break;
            int qty = Math.min(4, 60 - currentCount);
            deckCards.add(savedDeck.addCard(trainer, qty));
            currentCount += qty;
        }

        // 3. Fill the rest with basic energies (no copy limit)
        Card energy = basicEnergies.get(0);
        if (currentCount < 60) {
            int qty = 60 - currentCount;
            deckCards.add(savedDeck.addCard(energy, qty));
            currentCount += qty;
        }

        deckCardRepository.saveAll(deckCards);
    }

    // ── PRIVATE ──────────────────────────────────────────────────────

    private List<Card> resolveCards(List<String> apiIds) {
        if (apiIds == null || apiIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<Card> cards = new ArrayList<>(cardRepository.findByApiIdIn(apiIds));

        if (cards.size() < apiIds.size()) {
            List<String> foundApiIds = cards.stream().map(Card::getApiId).toList();
            List<String> missingApiIds = apiIds.stream()
                    .filter(id -> !foundApiIds.contains(id))
                    .toList();

            for (String missingId : missingApiIds) {
                Optional<Card> fallbackCard = Optional.empty();
                try {
                    UUID uuid = UUID.fromString(missingId);
                    fallbackCard = cardRepository.findById(uuid);
                } catch (IllegalArgumentException ignored) {}

                if (fallbackCard.isPresent()) {
                    cards.add(fallbackCard.get());
                } else {
                    throw new CardNotFoundException(missingId);
                }
            }
        }
        return cards;
    }

    private Card resolveCard(String apiId) {
        return cardRepository.findByApiId(apiId)
                .or(() -> {
                    try {
                        UUID uuid = UUID.fromString(apiId);
                        return cardRepository.findById(uuid);
                    } catch (IllegalArgumentException e) {
                        return Optional.empty();
                    }
                })
                .orElseThrow(() -> new CardNotFoundException(apiId));
    }

    private Deck getDeckOrThrow(Long deckId) {
        return deckRepository.findByIdWithCards(deckId)
                .orElseThrow(() -> new DeckNotFoundException(deckId));
    }

    private void verifyOwnership(Deck deck, Long ownerId) {
        // Objects.equals handles null values safely
        if (!Objects.equals(deck.getOwner().getId(), ownerId)) {
            throw new DeckAccessDeniedException(deck.getId());
        }
    }
}