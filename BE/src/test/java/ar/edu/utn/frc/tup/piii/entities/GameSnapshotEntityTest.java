package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class GameSnapshotEntityTest {

    @Test
    void shouldCreateEntityWithNoArgsConstructor() {
        // When
        GameSnapshotEntity entity = new GameSnapshotEntity();

        // Then
        assertNotNull(entity);
        assertNull(entity.getId());
        assertNull(entity.getMatchId());
        assertNull(entity.getSnapshotData());
        assertNull(entity.getTimestamp());
        assertEquals(0, entity.getVersion());
    }

    @Test
    void shouldCreateEntityWithAllArgsConstructor() {
        // Given
        Long id = 1L;
        Long matchId = 100L;
        String snapshotData = "{\"gameState\":\"test\"}";
        LocalDateTime timestamp = LocalDateTime.of(2024, 1, 15, 10, 30, 0);
        int version = 1;

        // When
        GameSnapshotEntity entity = new GameSnapshotEntity(id, matchId, snapshotData, timestamp, version);

        // Then
        assertNotNull(entity);
        assertEquals(id, entity.getId());
        assertEquals(matchId, entity.getMatchId());
        assertEquals(snapshotData, entity.getSnapshotData());
        assertEquals(timestamp, entity.getTimestamp());
        assertEquals(version, entity.getVersion());
    }

    @Test
    void shouldSetAndGetId() {
        // Given
        GameSnapshotEntity entity = new GameSnapshotEntity();
        Long expectedId = 42L;

        // When
        entity.setId(expectedId);

        // Then
        assertEquals(expectedId, entity.getId());
    }

    @Test
    void shouldSetAndGetMatchId() {
        // Given
        GameSnapshotEntity entity = new GameSnapshotEntity();
        Long expectedMatchId = 999L;

        // When
        entity.setMatchId(expectedMatchId);

        // Then
        assertEquals(expectedMatchId, entity.getMatchId());
    }

    @Test
    void shouldSetAndGetSnapshotData() {
        // Given
        GameSnapshotEntity entity = new GameSnapshotEntity();
        String expectedSnapshotData = "{\"activePokemon\":\"Charizard\",\"prizes\":6}";

        // When
        entity.setSnapshotData(expectedSnapshotData);

        // Then
        assertEquals(expectedSnapshotData, entity.getSnapshotData());
    }

    @Test
    void shouldSetAndGetTimestamp() {
        // Given
        GameSnapshotEntity entity = new GameSnapshotEntity();
        LocalDateTime expectedTimestamp = LocalDateTime.of(2024, 3, 20, 14, 45, 30);

        // When
        entity.setTimestamp(expectedTimestamp);

        // Then
        assertEquals(expectedTimestamp, entity.getTimestamp());
    }

    @Test
    void shouldSetAndGetVersion() {
        // Given
        GameSnapshotEntity entity = new GameSnapshotEntity();
        int expectedVersion = 5;

        // When
        entity.setVersion(expectedVersion);

        // Then
        assertEquals(expectedVersion, entity.getVersion());
    }

    @Test
    void shouldHaveCorrectToString() {
        // Given
        GameSnapshotEntity entity = new GameSnapshotEntity(
            1L,
            100L,
            "{\"turn\":1}",
            LocalDateTime.of(2024, 1, 1, 12, 0, 0),
            1
        );

        // When
        String toStringResult = entity.toString();

        // Then
        assertNotNull(toStringResult);
        assertTrue(toStringResult.contains("100"));
        assertTrue(toStringResult.contains("{\"turn\":1}"));
    }

    @Test
    void shouldCompareEqualsByReference() {
        // Given
        GameSnapshotEntity entity1 = new GameSnapshotEntity(
            1L, 100L, "{\"test\":true}", null, 1
        );
        GameSnapshotEntity entity2 = new GameSnapshotEntity(
            1L, 100L, "{\"test\":true}", null, 1
        );
        GameSnapshotEntity entity3 = entity1;

        // When & Then
        assertNotEquals(entity2, entity1);
        assertEquals(entity3, entity1);
    }
}
