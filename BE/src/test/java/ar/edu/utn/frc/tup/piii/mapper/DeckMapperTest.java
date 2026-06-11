package ar.edu.utn.frc.tup.piii.mapper;

import ar.edu.utn.frc.tup.piii.dtos.response.DeckCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.*;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeckMapperTest {

    private DeckMapper deckMapper;
    private Deck deck;
    private DeckCard deckCard;
    private User owner;
    private Card card;

    @BeforeEach
    void setUp() {
        deckMapper = new DeckMapper();
        owner = new User("owner", "owner@test.com", "pass");
        setField(owner, "id", 1L);
        deck = new Deck("Test Deck", "Desc", owner);
        setField(deck, "id", 10L);
        deck.setValid(true);
        card = createCard("xy1-1", "Pikachu");
        card.setImageUrlSmall("http://example.com/pikachu.png");
        card.setSubtypes(List.of("Basic"));
        deckCard = new DeckCard(deck, card, 4);
        setField(deckCard, "id", 100L);
        deck.getCards().add(deckCard);
        setField(deck, "createdAt", LocalDateTime.now());
        setField(deck, "updatedAt", LocalDateTime.now());
    }

    @Test
    void toCardDTO_shouldMapCorrectly() {
        DeckCardDTO dto = deckMapper.toCardDTO(deckCard);

        assertEquals(100L, dto.id());
        assertEquals("xy1-1", dto.cardApiId());
        assertEquals("Pikachu", dto.cardName());
        assertEquals("http://example.com/pikachu.png", dto.imageUrlSmall());
        assertEquals(CardSupertype.POKEMON, dto.supertype());
        assertEquals(List.of("Basic"), dto.subtypes());
        assertEquals(4, dto.quantity());
    }

    @Test
    void toCardDTO_shouldFallbackWhenCardIsNull() {
        DeckCard dc = new DeckCard();
        dc.setQuantity(2);
        setField(dc, "id", 200L);
        setField(dc, "cardApiId", "legacy-1");

        DeckCardDTO dto = deckMapper.toCardDTO(dc);

        assertEquals(200L, dto.id());
        assertEquals("legacy-1", dto.cardApiId());
        assertEquals("legacy-1", dto.cardName());
        assertNull(dto.imageUrlSmall());
        assertNull(dto.supertype());
        assertNull(dto.subtypes());
        assertEquals(2, dto.quantity());
    }

    @Test
    void toResponse_shouldMapCorrectly() {
        DeckResponse response = deckMapper.toResponse(deck);

        assertEquals(10L, response.id());
        assertEquals("Test Deck", response.name());
        assertEquals("Desc", response.description());
        assertEquals(1L, response.ownerId());
        assertEquals("owner", response.ownerUsername());
        assertEquals(4, response.totalCards());
        assertTrue(response.isValid());
        assertEquals(1, response.cards().size());
        assertEquals("xy1-1", response.cards().getFirst().cardApiId());
        assertNotNull(response.createdAt());
        assertNotNull(response.updatedAt());
    }

    @Test
    void toSummary_shouldMapCorrectly() {
        DeckSummaryDTO summary = deckMapper.toSummary(deck);

        assertEquals(10L, summary.id());
        assertEquals("Test Deck", summary.name());
        assertEquals("Desc", summary.description());
        assertEquals(4, summary.totalCards());
        assertTrue(summary.isValid());
        assertNotNull(summary.createdAt());
    }

    private Card createCard(String apiId, String name) {
        PokemonCard pkm = new PokemonCard();
        pkm.setApiId(apiId);
        pkm.setName(name);
        pkm.setSupertype(CardSupertype.POKEMON);
        return pkm;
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
