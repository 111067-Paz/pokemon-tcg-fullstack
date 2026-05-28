package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    private User owner;
    private Deck deck;

    @BeforeEach
    void setUp() {
        owner = new User("owner", "owner@test.com", "pass");
        setField(owner, "id", 1L);
        deck = new Deck("Test Deck", "Description", owner);
        setField(deck, "id", 10L);
    }

    @Test
    void constructorAndGetters_shouldWork() {
        assertEquals(10L, deck.getId());
        assertEquals("Test Deck", deck.getName());
        assertEquals("Description", deck.getDescription());
        assertEquals(owner, deck.getOwner());
        assertFalse(deck.isValid());
        assertNull(deck.getUpdatedAt());
        assertNotNull(deck.getCards());
    }

    @Test
    void setters_shouldModifyFields() {
        deck.setName("New Name");
        deck.setDescription("New Desc");
        deck.setValid(true);

        assertEquals("New Name", deck.getName());
        assertEquals("New Desc", deck.getDescription());
        assertTrue(deck.isValid());
    }

    @Test
    void totalCards_shouldReturnSumOfQuantities() {
        deck.getCards().add(new DeckCard(deck, "xy1-1", "Pikachu", 4));
        deck.getCards().add(new DeckCard(deck, "xy1-2", "Charmander", 2));

        assertEquals(6, deck.totalCards());
    }

    @Test
    void totalCards_shouldReturnZeroWhenNoCards() {
        assertEquals(0, deck.totalCards());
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
