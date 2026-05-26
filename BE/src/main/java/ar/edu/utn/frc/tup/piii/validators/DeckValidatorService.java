package ar.edu.utn.frc.tup.piii.validators;

import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.exceptions.DeckValidationException;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Validates decks against the declared TCG rules.
 */
@Service
@RequiredArgsConstructor
public class DeckValidatorService {

    private static final int MAX_DECK_SIZE = 60;
    private static final int MAX_COPY_LIMIT = 4;
    private static final int MAX_ACE_SPEC_CARDS = 1;

    private final DeckRepository deckRepository;

    /**
     * Validates a deck and persists the validation state.
     *
     * @param deckId deck identifier
     * @return validation result
     */
    @Transactional
    public DeckValidationResult validate(Long deckId) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new DeckValidationException("Deck with id " + deckId + " was not found."));

        List<DeckCard> deckCards = deck.getDeckCards() == null ? List.of() : deck.getDeckCards();
        List<String> errors = new ArrayList<>();

        checkExactly60Cards(deckCards).ifPresent(errors::add);
        errors.addAll(checkMaxFourCopiesErrors(deckCards));
        checkMaxOneAceSpec(deckCards).ifPresent(errors::add);
        checkAtLeastOneBasicPokemon(deckCards).ifPresent(errors::add);

        deck.setValid(errors.isEmpty());
        deckRepository.save(deck);

        return new DeckValidationResult(errors.isEmpty(), errors);
    }

    /**
     * Checks that the deck contains exactly 60 cards.
     *
     * @param deckCards deck cards
     * @return error message when invalid
     */
    public Optional<String> checkExactly60Cards(List<DeckCard> deckCards) {
        int totalCards = totalQuantity(deckCards);
        if (totalCards != MAX_DECK_SIZE) {
            return Optional.of("Deck must contain exactly 60 cards. Current count: " + totalCards + ".");
        }
        return Optional.empty();
    }

    /**
     * Checks the 4-copy rule.
     *
     * @param deckCards deck cards
     * @return first error message when invalid
     */
    public Optional<String> checkMaxFourCopies(List<DeckCard> deckCards) {
        List<String> errors = checkMaxFourCopiesErrors(deckCards);
        return errors.isEmpty() ? Optional.empty() : Optional.of(errors.getFirst());
    }

    /**
     * Checks the Ace Spec limit.
     *
     * @param deckCards deck cards
     * @return error message when invalid
     */
    public Optional<String> checkMaxOneAceSpec(List<DeckCard> deckCards) {
        long aceSpecCount = deckCards.stream()
                .filter(this::isAceSpecCard)
                .mapToLong(this::quantityOf)
                .sum();
        if (aceSpecCount > MAX_ACE_SPEC_CARDS) {
            return Optional.of("Deck cannot contain more than 1 Ace Spec card.");
        }
        return Optional.empty();
    }

    /**
     * Checks that the deck contains at least one Basic Pokemon.
     *
     * @param deckCards deck cards
     * @return error message when invalid
     */
    public Optional<String> checkAtLeastOneBasicPokemon(List<DeckCard> deckCards) {
        long basicPokemonCount = deckCards.stream()
                .filter(this::isBasicPokemonCard)
                .mapToLong(this::quantityOf)
                .sum();
        if (basicPokemonCount < 1) {
            return Optional.of("Deck must contain at least 1 Basic Pokemon.");
        }
        return Optional.empty();
    }

    private List<String> checkMaxFourCopiesErrors(List<DeckCard> deckCards) {
        Map<String, Integer> countsByCardName = new HashMap<>();
        for (DeckCard deckCard : deckCards) {
            Card card = deckCard.getCard();
            if (isBasicEnergy(card)) {
                continue;
            }
            countsByCardName.merge(cardName(card), quantityOf(deckCard), Integer::sum);
        }

        List<String> errors = new ArrayList<>();
        countsByCardName.forEach((cardName, count) -> {
            if (count > MAX_COPY_LIMIT) {
                errors.add("Card '" + cardName + "' exceeds the 4-copy limit. Current count: " + count + ".");
            }
        });
        return errors;
    }

    private int totalQuantity(List<DeckCard> deckCards) {
        return deckCards.stream().mapToInt(this::quantityOf).sum();
    }

    private int quantityOf(DeckCard deckCard) {
        return deckCard == null ? 0 : Math.max(deckCard.getQuantity(), 0);
    }

    private boolean isAceSpecCard(DeckCard deckCard) {
        Card card = deckCard.getCard();
        return card instanceof TrainerCard trainerCard
                && trainerCard.getTrainerSubtype() == TrainerSubtype.ACE_SPEC;
    }

    private boolean isBasicPokemonCard(DeckCard deckCard) {
        Card card = deckCard.getCard();
        return card instanceof PokemonCard pokemonCard
                && pokemonCard.getStage() == PokemonStage.BASIC;
    }

    private boolean isBasicEnergy(Card card) {
        return card instanceof EnergyCard energyCard && energyCard.getIsBasic();
    }

    private String cardName(Card card) {
        return card == null || card.getName() == null ? "Unknown card" : card.getName();
    }
}
