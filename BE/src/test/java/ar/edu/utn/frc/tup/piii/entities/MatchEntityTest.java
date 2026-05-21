package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MatchEntityTest {

    @Test
    void shouldCreateEntityWithNoArgsConstructor() {
        // When
        MatchEntity entity = new MatchEntity();

        // Then
        assertNotNull(entity);
        assertNull(entity.getId());
        assertNull(entity.getStatus());
        assertNull(entity.getPlayer1Id());
        assertNull(entity.getPlayer2Id());
        assertNull(entity.getDeck1Id());
        assertNull(entity.getDeck2Id());
        assertNull(entity.getCreatedAt());
        assertNull(entity.getUpdatedAt());
        assertEquals(0, entity.getVersion());
    }

    @Test
    void shouldCreateEntityWithAllArgsConstructor() {
        // Given
        Long id = 1L;
        MatchStatus status = MatchStatus.WAITING;
        Long player1Id = 10L;
        Long player2Id = 20L;
        Long deck1Id = 100L;
        Long deck2Id = 200L;
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 15, 10, 30, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2024, 1, 15, 10, 35, 0);
        int version = 1;

        // When
        MatchEntity entity = new MatchEntity(
            id, status, player1Id, player2Id, deck1Id, deck2Id, createdAt, updatedAt, version
        );

        // Then
        assertNotNull(entity);
        assertEquals(id, entity.getId());
        assertEquals(status, entity.getStatus());
        assertEquals(player1Id, entity.getPlayer1Id());
        assertEquals(player2Id, entity.getPlayer2Id());
        assertEquals(deck1Id, entity.getDeck1Id());
        assertEquals(deck2Id, entity.getDeck2Id());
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
    void shouldSetAndGetPlayer1Id() {
        // Given
        MatchEntity entity = new MatchEntity();
        Long expectedPlayer1Id = 777L;

        // When
        entity.setPlayer1Id(expectedPlayer1Id);

        // Then
        assertEquals(expectedPlayer1Id, entity.getPlayer1Id());
    }

    @Test
    void shouldSetAndGetPlayer2Id() {
        // Given
        MatchEntity entity = new MatchEntity();
        Long expectedPlayer2Id = 888L;

        // When
        entity.setPlayer2Id(expectedPlayer2Id);

        // Then
        assertEquals(expectedPlayer2Id, entity.getPlayer2Id());
    }

    @Test
    void shouldSetAndGetDeck1Id() {
        // Given
        MatchEntity entity = new MatchEntity();
        Long expectedDeck1Id = 999L;

        // When
        entity.setDeck1Id(expectedDeck1Id);

        // Then
        assertEquals(expectedDeck1Id, entity.getDeck1Id());
    }

    @Test
    void shouldSetAndGetDeck2Id() {
        // Given
        MatchEntity entity = new MatchEntity();
        Long expectedDeck2Id = 1000L;

        // When
        entity.setDeck2Id(expectedDeck2Id);

        // Then
        assertEquals(expectedDeck2Id, entity.getDeck2Id());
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
    void shouldHaveCorrectToString() {
        // Given
        MatchEntity entity = new MatchEntity(
            1L,
            MatchStatus.SETUP,
            10L,
            20L,
            100L,
            200L,
            LocalDateTime.of(2024, 1, 1, 12, 0, 0),
            LocalDateTime.of(2024, 1, 1, 12, 5, 0),
            1
        );

        // When
        String toStringResult = entity.toString();

        // Then
        assertNotNull(toStringResult);
        assertTrue(toStringResult.contains("SETUP"));
        assertTrue(toStringResult.contains("10"));
    }

    @Test
    void shouldCompareEqualsByReference() {
        // Given
        MatchEntity entity1 = new MatchEntity(
            1L, MatchStatus.WAITING, 10L, null, 100L, null, null, null, 1
        );
        MatchEntity entity2 = new MatchEntity(
            1L, MatchStatus.WAITING, 10L, null, 100L, null, null, null, 1
        );
        MatchEntity entity3 = entity1;

        // When & Then
        assertNotEquals(entity2, entity1);
        assertEquals(entity3, entity1);
    }
}
