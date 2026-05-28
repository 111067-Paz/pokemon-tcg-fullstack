package ar.edu.utn.frc.tup.piii.validators;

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
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeckValidatorServiceTest {

    @Mock
    private DeckRepository deckRepository;

    @InjectMocks
    private DeckValidatorService deckValidatorService;

    @Test
    void validate_shouldReturnValidResult_whenDeckMeetsAllRules() {
        Deck deck = deckWithCards(validCardList());
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));
        when(deckRepository.save(any(Deck.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeckValidationResult result = deckValidatorService.validate(1L);

        assertThat(result.valid()).isTrue();
        assertThat(result.errors()).isEmpty();
        assertThat(deck.isValid()).isTrue();
        verify(deckRepository).save(deck);
    }

    @Test
    void validate_shouldReturnError_whenDeckDoesNotContainExactlySixtyCards() {
        List<DeckCard> cards = new ArrayList<>();
        cards.add(deckCard(basicPokemonCard("bulbasaur"), 1));
        cards.add(deckCard(basicEnergyCard(), 58));
        Deck deck = deckWithCards(cards);
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));
        when(deckRepository.save(any(Deck.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeckValidationResult result = deckValidatorService.validate(1L);

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).contains("Deck must contain exactly 60 cards. Current count: 59.");
        assertThat(deck.isValid()).isFalse();
    }

    @Test
    void validate_shouldReturnError_whenDeckExceedsCopyLimit() {
        List<DeckCard> cards = new ArrayList<>();
        cards.add(deckCard(pokemonCard("pikachu", PokemonStage.BASIC), 5));
        cards.addAll(fillUntilSixty(cards, basicEnergyCard()));
        Deck deck = deckWithCards(cards);
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));
        when(deckRepository.save(any(Deck.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeckValidationResult result = deckValidatorService.validate(1L);

        assertThat(result.errors()).contains("Card 'Pikachu' exceeds the 4-copy limit. Current count: 5.");
    }

    @Test
    void validate_shouldIgnoreBasicEnergy_whenCheckingCopyLimit() {
        List<DeckCard> cards = new ArrayList<>();
        cards.add(deckCard(basicEnergyCard(), 10));
        cards.addAll(fillUntilSixty(cards, basicPokemonCard("bulbasaur")));
        Deck deck = deckWithCards(cards);
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));
        when(deckRepository.save(any(Deck.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeckValidationResult result = deckValidatorService.validate(1L);

        assertThat(result.errors()).doesNotContain(
                "Card 'Basic Energy' exceeds the 4-copy limit. Current count: 10.");
    }

    @Test
    void validate_shouldReturnError_whenDeckHasMoreThanOneAceSpec() {
        List<DeckCard> cards = new ArrayList<>();
        cards.add(deckCard(aceSpecCard("ace-spec-1"), 1));
        cards.add(deckCard(aceSpecCard("ace-spec-2"), 1));
        cards.addAll(fillUntilSixty(cards, basicPokemonCard("bulbasaur")));
        Deck deck = deckWithCards(cards);
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));
        when(deckRepository.save(any(Deck.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeckValidationResult result = deckValidatorService.validate(1L);

        assertThat(result.errors()).contains("Deck cannot contain more than 1 Ace Spec card.");
    }

    @Test
    void validate_shouldReturnError_whenDeckHasNoBasicPokemon() {
        List<DeckCard> cards = new ArrayList<>();
        cards.add(deckCard(aceSpecCard("ace-spec-1"), 1));
        cards.addAll(fillUntilSixty(cards, basicEnergyCard()));
        Deck deck = deckWithCards(cards);
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));
        when(deckRepository.save(any(Deck.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DeckValidationResult result = deckValidatorService.validate(1L);

        assertThat(result.errors()).contains("Deck must contain at least 1 Basic Pokemon.");
    }

    @Test
    void validate_shouldThrowDeckValidationException_whenDeckDoesNotExist() {
        when(deckRepository.findById(999L)).thenReturn(Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> deckValidatorService.validate(999L))
                .isInstanceOf(DeckValidationException.class)
                .hasMessage("Deck with id 999 was not found.");
    }

    private Deck deckWithCards(List<DeckCard> cards) {
        Deck deck = new Deck();
        deck.setId(1L);
        deck.setDeckCards(cards);
        cards.forEach(card -> card.setDeck(deck));
        return deck;
    }

    private List<DeckCard> validCardList() {
        List<DeckCard> cards = new ArrayList<>();
        cards.add(deckCard(basicPokemonCard("bulbasaur"), 4));
        cards.add(deckCard(pokemonCard("ivysaur", PokemonStage.STAGE_1), 4));
        cards.add(deckCard(aceSpecCard("ace-spec"), 1));
        cards.add(deckCard(basicEnergyCard(), 3));
        for (int i = 1; i <= 12; i++) {
            cards.add(deckCard(trainerCard("item-" + i, TrainerSubtype.ITEM), 4));
        }
        return cards;
    }

    private List<DeckCard> fillUntilSixty(List<DeckCard> currentCards, ar.edu.utn.frc.tup.piii.entities.Card card) {
        int total = currentCards.stream().mapToInt(DeckCard::getQuantity).sum();
        List<DeckCard> cards = new ArrayList<>();
        if (total < 60) {
            cards.add(deckCard(card, 60 - total));
        }
        return cards;
    }

    private DeckCard deckCard(ar.edu.utn.frc.tup.piii.entities.Card card, int quantity) {
        DeckCard deckCard = new DeckCard();
        deckCard.setCard(card);
        deckCard.setQuantity(quantity);
        return deckCard;
    }

    private PokemonCard basicPokemonCard(String name) {
        PokemonCard card = pokemonCard(name, PokemonStage.BASIC);
        return card;
    }

    private PokemonCard pokemonCard(String name, PokemonStage stage) {
        PokemonCard card = new PokemonCard();
        card.setApiId(UUID.randomUUID().toString());
        card.setName(capitalize(name));
        card.setSupertype(CardSupertype.POKEMON);
        card.setStage(stage);
        return card;
    }

    private EnergyCard basicEnergyCard() {
        EnergyCard card = new EnergyCard();
        card.setApiId(UUID.randomUUID().toString());
        card.setName("Basic Energy");
        card.setSupertype(CardSupertype.ENERGY);
        card.setIsBasic(true);
        return card;
    }

    private TrainerCard aceSpecCard(String name) {
        TrainerCard card = new TrainerCard();
        card.setApiId(UUID.randomUUID().toString());
        card.setName(capitalize(name));
        card.setSupertype(CardSupertype.TRAINER);
        card.setTrainerSubtype(TrainerSubtype.ACE_SPEC);
        return card;
    }

    private TrainerCard trainerCard(String name, TrainerSubtype subtype) {
        TrainerCard card = new TrainerCard();
        card.setApiId(UUID.randomUUID().toString());
        card.setName(capitalize(name));
        card.setSupertype(CardSupertype.TRAINER);
        card.setTrainerSubtype(subtype);
        return card;
    }

    private String capitalize(String value) {
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }
}
