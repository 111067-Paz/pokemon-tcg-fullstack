package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.GameLogEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.GameLogEntity;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.repositories.GameLogRepository;
import ar.edu.utn.frc.tup.piii.services.impl.GameLogServiceImpl;
import ar.edu.utn.frc.tup.piii.mappers.GameLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameLogServiceTest {

    @Mock
    private GameLogRepository gameLogRepository;

    @Mock
    private GameLogMapper gameLogMapper;

    @InjectMocks
    private GameLogServiceImpl gameLogService;

    private GameLogEntity gameLogEntity;
    private GameLogEntryDTO gameLogEntryDTO;

    @BeforeEach
    void setUp() {
        gameLogEntity = new GameLogEntity();
        gameLogEntity.setId(1L);
        gameLogEntity.setMatchId(1L);
        gameLogEntity.setTurnNumber(1);
        gameLogEntity.setActionType(GameActionType.DRAW_CARD);
        gameLogEntity.setPlayerId(1L);
        gameLogEntity.setPayloadJson("{\"type\":\"DRAW_CARD\"}");
        gameLogEntity.setDescription("Player drew a card");
        gameLogEntity.setTimestamp(null);
        
        gameLogEntryDTO = new GameLogEntryDTO(1L, 1L, 1, GameActionType.DRAW_CARD, 1L, "{\"type\":\"DRAW_CARD\"}", "Player drew a card", null);
    }

    @Test
    void logAction_Success() {
        // Given
        when(gameLogRepository.save(any(GameLogEntity.class))).thenReturn(gameLogEntity);

        // When
        gameLogService.logAction(1L, 1, GameActionType.DRAW_CARD, 1L, "{\"type\":\"DRAW_CARD\"}", "Player drew a card");

        // Then
        verify(gameLogRepository, times(1)).save(any(GameLogEntity.class));
    }

    @Test
    void getLogsForMatch_Success() {
        // Given
        List<GameLogEntity> gameLogEntities = List.of(gameLogEntity);
        when(gameLogRepository.findByMatchIdOrderByTimestampAsc(1L)).thenReturn(gameLogEntities);
        when(gameLogMapper.toDTO(gameLogEntity)).thenReturn(gameLogEntryDTO);

        // When
        List<GameLogEntryDTO> result = gameLogService.getLogsForMatch(1L);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        
        verify(gameLogRepository, times(1)).findByMatchIdOrderByTimestampAsc(1L);
        verify(gameLogMapper, times(1)).toDTO(gameLogEntity);
    }
}