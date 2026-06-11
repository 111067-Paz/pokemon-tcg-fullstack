package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class GameLogEntityTest {

    @Test
    void shouldCreateEntityWithNoArgsConstructor() {
        // When
        GameLogEntity entity = new GameLogEntity();

        // Then
        assertNotNull(entity);
        assertNull(entity.getId());
        assertNull(entity.getMatchId());
        assertNull(entity.getTurnNumber());
        assertNull(entity.getActionType());
        assertNull(entity.getPlayerId());
        assertNull(entity.getPayloadJson());
        assertNull(entity.getDescription());
        assertNull(entity.getTimestamp());
    }

    @Test
    void shouldCreateEntityWithAllArgsConstructor() {
        // Given
        Long id = 1L;
        Long matchId = 100L;
        GameActionType actionType = GameActionType.DRAW_CARD;
        Long playerId = 50L;
        Integer turnNumber = 3;
        String payloadJson = "{\"action\":\"test\"}";
        String description = "Test action log";
        LocalDateTime timestamp = LocalDateTime.of(2024, 1, 15, 10, 30, 0);

        // When
        GameLogEntity entity = new GameLogEntity(id, matchId, actionType, playerId, turnNumber, payloadJson, description, timestamp);

        // Then
        assertNotNull(entity);
        assertEquals(id, entity.getId());
        assertEquals(matchId, entity.getMatchId());
        assertEquals(turnNumber, entity.getTurnNumber());
        assertEquals(actionType, entity.getActionType());
        assertEquals(playerId, entity.getPlayerId());
        assertEquals(payloadJson, entity.getPayloadJson());
        assertEquals(description, entity.getDescription());
        assertEquals(timestamp, entity.getTimestamp());
    }

    @Test
    void shouldSetAndGetId() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        Long expectedId = 42L;

        // When
        entity.setId(expectedId);

        // Then
        assertEquals(expectedId, entity.getId());
    }

    @Test
    void shouldSetAndGetMatchId() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        Long expectedMatchId = 999L;

        // When
        entity.setMatchId(expectedMatchId);

        // Then
        assertEquals(expectedMatchId, entity.getMatchId());
    }

    @Test
    void shouldSetAndGetTurnNumber() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        Integer expectedTurnNumber = 5;

        // When
        entity.setTurnNumber(expectedTurnNumber);

        // Then
        assertEquals(expectedTurnNumber, entity.getTurnNumber());
    }

    @Test
    void shouldSetAndGetActionType() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        GameActionType expectedActionType = GameActionType.PLAY_BASIC_POKEMON;

        // When
        entity.setActionType(expectedActionType);

        // Then
        assertEquals(expectedActionType, entity.getActionType());
    }

    @Test
    void shouldSetAndGetPlayerId() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        Long expectedPlayerId = 777L;

        // When
        entity.setPlayerId(expectedPlayerId);

        // Then
        assertEquals(expectedPlayerId, entity.getPlayerId());
    }

    @Test
    void shouldSetAndGetPayloadJson() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        String expectedPayloadJson = "{}";

        // When
        entity.setPayloadJson(expectedPayloadJson);

        // Then
        assertEquals(expectedPayloadJson, entity.getPayloadJson());
    }

    @Test
    void shouldSetAndGetDescription() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        String expectedDescription = "Player attached energy to Active Pokemon";

        // When
        entity.setDescription(expectedDescription);

        // Then
        assertEquals(expectedDescription, entity.getDescription());
    }

    @Test
    void shouldSetAndGetTimestamp() {
        // Given
        GameLogEntity entity = new GameLogEntity();
        LocalDateTime expectedTimestamp = LocalDateTime.of(2024, 3, 20, 14, 45, 30);

        // When
        entity.setTimestamp(expectedTimestamp);

        // Then
        assertEquals(expectedTimestamp, entity.getTimestamp());
    }

    @Test
    void shouldHaveCorrectToString() {
        // Given
        GameLogEntity entity = new GameLogEntity(
            1L,
            100L,
            GameActionType.END_TURN,
            50L,
            2,
            "{}",
            "End turn action",
            LocalDateTime.of(2024, 1, 1, 12, 0, 0)
        );

        // When
        String toStringResult = entity.toString();

        // Then — no @ToString on entity, default Object.toString() applies
        assertNotNull(toStringResult);
        assertFalse(toStringResult.isEmpty());
    }

    @Test
    void shouldCompareEqualsByReference() {
        // Given
        GameLogEntity entity1 = new GameLogEntity(
            1L, 100L, GameActionType.DRAW_CARD, 50L, 1, "{}", "Test", null
        );
        GameLogEntity entity2 = new GameLogEntity(
            1L, 100L, GameActionType.DRAW_CARD, 50L, 1, "{}", "Test", null
        );
        GameLogEntity entity3 = entity1;

        // When & Then
        assertNotEquals(entity2, entity1);
        assertEquals(entity3, entity1);
    }
}
