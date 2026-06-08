package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.GameSnapshotEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameSnapshotRepository;
import ar.edu.utn.frc.tup.piii.services.impl.GamePersistenceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.mockito.ArgumentCaptor;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GamePersistenceServiceTest {

    @Mock
    private GameSnapshotRepository gameSnapshotRepository;

    @InjectMocks
    private GamePersistenceServiceImpl gamePersistenceService;

    private GameSnapshotEntity gameSnapshotEntity;

    @BeforeEach
    void setUp() {
        gameSnapshotEntity = new GameSnapshotEntity();
        gameSnapshotEntity.setId(1L);
        gameSnapshotEntity.setMatchId(1L);
        gameSnapshotEntity.setSnapshotData("{\"gameState\": \"test\"}");
        gameSnapshotEntity.setTimestamp(null);
    }

    @Test
    void saveSnapshot_Success() {
        // Given
        ArgumentCaptor<GameSnapshotEntity> captor = ArgumentCaptor.forClass(GameSnapshotEntity.class);
        when(gameSnapshotRepository.save(any(GameSnapshotEntity.class))).thenReturn(gameSnapshotEntity);

        // When
        gamePersistenceService.saveSnapshot(1L, "{\"gameState\": \"test\"}");

        // Then
        verify(gameSnapshotRepository, times(1)).save(captor.capture());
        GameSnapshotEntity savedEntity = captor.getValue();
        assertNull(savedEntity.getId());
        assertEquals(1L, savedEntity.getMatchId());
        assertEquals("{\"gameState\": \"test\"}", savedEntity.getSnapshotData());
        verify(gameSnapshotRepository, never()).findLatestByMatchId(anyLong());
    }

    @Test
    void saveSnapshot_WhenLatestExists_StillInsertsNewSnapshot() {
        // Given
        GameSnapshotEntity latestSnapshot = new GameSnapshotEntity();
        latestSnapshot.setId(99L);
        latestSnapshot.setMatchId(1L);
        latestSnapshot.setSnapshotData("{\"gameState\": \"old\"}");

        ArgumentCaptor<GameSnapshotEntity> captor = ArgumentCaptor.forClass(GameSnapshotEntity.class);
        when(gameSnapshotRepository.save(any(GameSnapshotEntity.class))).thenReturn(gameSnapshotEntity);

        // When
        gamePersistenceService.saveSnapshot(1L, "{\"gameState\": \"new\"}");

        // Then
        verify(gameSnapshotRepository, times(1)).save(captor.capture());
        GameSnapshotEntity savedEntity = captor.getValue();
        assertNull(savedEntity.getId());
        assertEquals(1L, savedEntity.getMatchId());
        assertEquals("{\"gameState\": \"new\"}", savedEntity.getSnapshotData());
        assertEquals("{\"gameState\": \"old\"}", latestSnapshot.getSnapshotData());
        verify(gameSnapshotRepository, never()).findLatestByMatchId(anyLong());
    }

    @Test
    void getLatestSnapshot_Success() {
        // Given
        when(gameSnapshotRepository.findLatestByMatchId(1L))
                .thenReturn(Optional.of(gameSnapshotEntity));

        // When
        String result = gamePersistenceService.getLatestSnapshot(1L);

        // Then
        assertNotNull(result);
        assertEquals("{\"gameState\": \"test\"}", result);
        
        verify(gameSnapshotRepository, times(1)).findLatestByMatchId(1L);
    }

    @Test
    void getLatestSnapshot_NotFound_ReturnsNull() {
        // Given
        when(gameSnapshotRepository.findLatestByMatchId(1L))
                .thenReturn(Optional.empty());

        // When
        String result = gamePersistenceService.getLatestSnapshot(1L);

        // Then
        assertNull(result);
        
        verify(gameSnapshotRepository, times(1)).findLatestByMatchId(1L);
    }
}
