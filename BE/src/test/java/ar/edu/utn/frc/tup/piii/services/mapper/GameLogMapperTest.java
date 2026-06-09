package ar.edu.utn.frc.tup.piii.services.mapper;

import ar.edu.utn.frc.tup.piii.dtos.GameLogEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.GameLogEntity;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.mappers.GameLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class GameLogMapperTest {

    private GameLogMapper mapper;
    private GameLogEntity entity;
    private LocalDateTime testTimestamp;

    @BeforeEach
    void setUp() {
        mapper = new GameLogMapper();
        testTimestamp = LocalDateTime.of(2024, 1, 15, 10, 30, 45);
        
        entity = new GameLogEntity();
        entity.setId(1L);
        entity.setMatchId(100L);
        entity.setTurnNumber(1);
        entity.setActionType(GameActionType.DRAW_CARD);
        entity.setPlayerId(50L);
        entity.setPayloadJson("{\"action\":\"test\"}");
        entity.setDescription("Player drew a card");
        entity.setTimestamp(testTimestamp);
    }

    @Test
    void toDTO_Success() {
        // When
        GameLogEntryDTO result = mapper.toDTO(entity);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(100L, result.matchId());
        assertEquals(1, result.turnNumber());
        assertEquals(GameActionType.DRAW_CARD, result.actionType());
        assertEquals(50L, result.playerId());
        assertEquals("{\"action\":\"test\"}", result.payloadJson());
        assertEquals("Player drew a card", result.description());
        assertEquals(testTimestamp, result.timestamp());
    }

    @Test
    void toDTO_WithNullFields() {
        // Given
        GameLogEntity nullEntity = new GameLogEntity();
        nullEntity.setId(2L);
        nullEntity.setMatchId(200L);
        nullEntity.setTurnNumber(null);
        nullEntity.setActionType(GameActionType.END_TURN);
        nullEntity.setPlayerId(null);
        nullEntity.setPayloadJson(null);
        nullEntity.setDescription(null);
        nullEntity.setTimestamp(null);

        // When
        GameLogEntryDTO result = mapper.toDTO(nullEntity);

        // Then
        assertNotNull(result);
        assertEquals(2L, result.id());
        assertEquals(200L, result.matchId());
        assertNull(result.turnNumber());
        assertEquals(GameActionType.END_TURN, result.actionType());
        assertNull(result.playerId());
        assertNull(result.payloadJson());
        assertNull(result.description());
        assertNull(result.timestamp());
    }

    @Test
    void toDTO_WithDifferentActionTypes() {
        // Given
        entity.setActionType(GameActionType.PLAY_BASIC_POKEMON);

        // When
        GameLogEntryDTO result = mapper.toDTO(entity);

        // Then
        assertEquals(GameActionType.PLAY_BASIC_POKEMON, result.actionType());
    }

    @Test
    void toDTO_PreservesAllFieldValues() {
        // Given
        entity.setId(Long.MAX_VALUE);
        entity.setMatchId(Long.MAX_VALUE);
        entity.setPlayerId(Long.MAX_VALUE);
        entity.setDescription("Very long description that should be preserved exactly as is");

        // When
        GameLogEntryDTO result = mapper.toDTO(entity);

        // Then
        assertEquals(Long.MAX_VALUE, result.id());
        assertEquals(Long.MAX_VALUE, result.matchId());
        assertEquals(Long.MAX_VALUE, result.playerId());
        assertEquals("Very long description that should be preserved exactly as is", result.description());
    }
}
