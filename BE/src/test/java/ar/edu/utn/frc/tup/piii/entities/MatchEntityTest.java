package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MatchEntityTest {

    private User createUser(Long id, String username) {
        User user = new User(username, username + "@test.com", "hash");
        user.setId(id);
        return user;
    }

    private Deck createDeck(Long id, String name, User owner) {
        Deck deck = new Deck(name, "test deck", owner);
        deck.setId(id);
        return deck;
    }

    @Test
    void shouldCreateEntityWithNoArgsConstructor() {
        // When
        MatchEntity entity = new MatchEntity();

        // Then
        assertNotNull(entity);
        assertNull(entity.getId());
        assertNull(entity.getStatus());
        assertNull(entity.getPlayer1());
        assertNull(entity.getPlayer2());
        assertNull(entity.getDeck1());
        assertNull(entity.getDeck2());
        assertNull(entity.getCreatedAt());
        assertNull(entity.getUpdatedAt());
        assertEquals(0, entity.getVersion());
    }

    @Test
    void shouldCreateEntityWithAllArgsConstructor() {
        // Given
        User player1 = createUser(10L, "player1");
        User player2 = createUser(20L, "player2");
        Deck deck1 = createDeck(100L, "deck1", player1);
        Deck deck2 = createDeck(200L, "deck2", player2);
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 15, 10, 30, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2024, 1, 15, 10, 35, 0);
        int version = 1;

        // When
        MatchEntity entity = new MatchEntity(
            1L, MatchStatus.WAITING, player1, player2, deck1, deck2, createdAt, updatedAt, version, false, false, null, null, null
        );

        // Then
        assertNotNull(entity);
        assertEquals(1L, entity.getId());
        assertEquals(MatchStatus.WAITING, entity.getStatus());
        assertEquals(player1, entity.getPlayer1());
        assertEquals(player2, entity.getPlayer2());
        assertEquals(deck1, entity.getDeck1());
        assertEquals(deck2, entity.getDeck2());
        assertEquals(createdAt, entity.getCreatedAt());
        assertEquals(updatedAt, entity.getUpdatedAt());
        assertEquals(version, entity.getVersion());
    }

    @Test
    void shouldSetAndGetId() {
        // Given
        MatchEntity entity = new MatchEntity();
        Long expectedId = 42L;

        // When
        entity.setId(expectedId);

        // Then
        assertEquals(expectedId, entity.getId());
    }

    @Test
    void shouldSetAndGetStatus() {
        // Given
        MatchEntity entity = new MatchEntity();
        MatchStatus expectedStatus = MatchStatus.ACTIVE;

        // When
        entity.setStatus(expectedStatus);

        // Then
        assertEquals(expectedStatus, entity.getStatus());
    }

    @Test
    void shouldSetAndGetPlayer1() {
        // Given
        MatchEntity entity = new MatchEntity();
        User player1 = createUser(10L, "player1");

        // When
        entity.setPlayer1(player1);

        // Then
        assertEquals(player1, entity.getPlayer1());
        assertEquals(10L, entity.getPlayer1().getId());
    }

    @Test
    void shouldSetAndGetPlayer2() {
        // Given
        MatchEntity entity = new MatchEntity();
        User player2 = createUser(20L, "player2");

        // When
        entity.setPlayer2(player2);

        // Then
        assertEquals(player2, entity.getPlayer2());
        assertEquals(20L, entity.getPlayer2().getId());
    }

    @Test
    void shouldSetAndGetDeck1() {
        // Given
        MatchEntity entity = new MatchEntity();
        User owner = createUser(10L, "owner");
        Deck deck1 = createDeck(100L, "deck1", owner);

        // When
        entity.setDeck1(deck1);

        // Then
        assertEquals(deck1, entity.getDeck1());
        assertEquals(100L, entity.getDeck1().getId());
    }

    @Test
    void shouldSetAndGetDeck2() {
        // Given
        MatchEntity entity = new MatchEntity();
        User owner = createUser(20L, "owner");
        Deck deck2 = createDeck(200L, "deck2", owner);

        // When
        entity.setDeck2(deck2);

        // Then
        assertEquals(deck2, entity.getDeck2());
        assertEquals(200L, entity.getDeck2().getId());
    }

    @Test
    void shouldSetAndGetCreatedAt() {
        // Given
        MatchEntity entity = new MatchEntity();
        LocalDateTime expectedCreatedAt = LocalDateTime.of(2024, 3, 20, 14, 45, 30);

        // When
        entity.setCreatedAt(expectedCreatedAt);

        // Then
        assertEquals(expectedCreatedAt, entity.getCreatedAt());
    }

    @Test
    void shouldSetAndGetUpdatedAt() {
        // Given
        MatchEntity entity = new MatchEntity();
        LocalDateTime expectedUpdatedAt = LocalDateTime.of(2024, 3, 21, 16, 50, 45);

        // When
        entity.setUpdatedAt(expectedUpdatedAt);

        // Then
        assertEquals(expectedUpdatedAt, entity.getUpdatedAt());
    }

    @Test
    void shouldSetAndGetVersion() {
        // Given
        MatchEntity entity = new MatchEntity();
        int expectedVersion = 5;

        // When
        entity.setVersion(expectedVersion);

        // Then
        assertEquals(expectedVersion, entity.getVersion());
    }

    @Test
    void shouldAllowNullPlayer2AndDeck2() {
        // Given
        User player1 = createUser(10L, "player1");
        Deck deck1 = createDeck(100L, "deck1", player1);

        // When
        MatchEntity entity = new MatchEntity();
        entity.setId(1L);
        entity.setStatus(MatchStatus.WAITING);
        entity.setPlayer1(player1);
        entity.setPlayer2(null);
        entity.setDeck1(deck1);
        entity.setDeck2(null);

        // Then
        assertNotNull(entity.getPlayer1());
        assertNull(entity.getPlayer2());
        assertNotNull(entity.getDeck1());
        assertNull(entity.getDeck2());
    }

    @Test
    void shouldCompareEqualsByReference() {
        // Given
        User player1 = createUser(10L, "player1");
        Deck deck1 = createDeck(100L, "deck1", player1);

        MatchEntity entity1 = new MatchEntity(
            1L, MatchStatus.WAITING, player1, null, deck1, null, null, null, 1, false, false, null, null, null
        );
        MatchEntity entity2 = new MatchEntity(
            1L, MatchStatus.WAITING, player1, null, deck1, null, null, null, 1, false, false, null, null, null
        );
        MatchEntity entity3 = entity1;

        // When & Then — no @EqualsAndHashCode, identity equality applies
        assertNotEquals(entity2, entity1);
        assertEquals(entity3, entity1);
    }
}
