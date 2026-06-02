package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckCardTest {

    private User owner;
    private Deck deck;
    private Card card;
    private DeckCard deckCard;

    @BeforeEach
    void setUp() {
        owner = new User("owner", "owner@test.com", "pass");
        setField(owner, "id", 1L);
        deck = new Deck("Test Deck", "Desc", owner);
        setField(deck, "id", 10L);
        card = createCard("xy1-1", "Pikachu");
        deckCard = new DeckCard(deck, card, 4);
        setField(deckCard, "id", 100L);
    }

    @Test
    void constructorAndGetters_shouldWork() {
        assertEquals(100L, deckCard.getId());
        assertEquals(deck, deckCard.getDeck());
        assertEquals(card, deckCard.getCard());
        assertEquals("xy1-1", deckCard.getCardApiId());
        assertEquals("xy1-1", deckCard.getCard().getApiId());
        assertEquals("Pikachu", deckCard.getCard().getName());
        assertEquals(4, deckCard.getQuantity());
    }

    @Test
    void setters_shouldModifyFields() {
        deckCard.setQuantity(2);
        assertEquals(2, deckCard.getQuantity());
    }

    @Test
    void setCard_shouldUpdateCardAndCardApiId() {
        Card newCard = createCard("xy1-2", "Charmander");
        deckCard.setCard(newCard);
        assertEquals(newCard, deckCard.getCard());
        assertEquals("xy1-2", deckCard.getCardApiId());
    }

    @Test
    void setCard_withNull_shouldNotChangeCardApiId() {
        deckCard.setCard(null);
        assertNull(deckCard.getCard());
        assertEquals("xy1-1", deckCard.getCardApiId());
    }

    private Card createCard(String apiId, String name) {
        PokemonCard card = new PokemonCard();
        card.setApiId(apiId);
        card.setName(name);
        card.setSupertype(CardSupertype.POKEMON);
        return card;
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
