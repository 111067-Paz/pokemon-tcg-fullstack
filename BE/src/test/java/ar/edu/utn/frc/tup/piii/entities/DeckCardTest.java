package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckCardTest {

    private User owner;
    private Deck deck;
    private DeckCard deckCard;

    @BeforeEach
    void setUp() {
        owner = new User("owner", "owner@test.com", "pass");
        setField(owner, "id", 1L);
        deck = new Deck("Test Deck", "Desc", owner);
        setField(deck, "id", 10L);
        deckCard = new DeckCard(deck, "xy1-1", "Pikachu", 4);
        setField(deckCard, "id", 100L);
    }

    @Test
    void constructorAndGetters_shouldWork() {
        assertEquals(100L, deckCard.getId());
        assertEquals(deck, deckCard.getDeck());
        assertEquals("xy1-1", deckCard.getCardApiId());
        assertEquals("Pikachu", deckCard.getCardName());
        assertEquals(4, deckCard.getQuantity());
    }

    @Test
    void setters_shouldModifyFields() {
        deckCard.setCardName("Raichu");
        deckCard.setQuantity(2);

        assertEquals("Raichu", deckCard.getCardName());
        assertEquals(2, deckCard.getQuantity());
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
