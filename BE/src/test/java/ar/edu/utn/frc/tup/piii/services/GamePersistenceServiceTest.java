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
        when(gameSnapshotRepository.save(any(GameSnapshotEntity.class))).thenReturn(gameSnapshotEntity);

        // When
        gamePersistenceService.saveSnapshot(1L, "{\"gameState\": \"test\"}");

        // Then
        verify(gameSnapshotRepository, times(1)).save(any(GameSnapshotEntity.class));
    }

    @Test
    void getLatestSnapshot_Success() {
        // Given
        when(gameSnapshotRepository.findFirstByMatchIdOrderByTimestampDesc(1L))
                .thenReturn(Optional.of(gameSnapshotEntity));

        // When
        String result = gamePersistenceService.getLatestSnapshot(1L);

        // Then
        assertNotNull(result);
        assertEquals("{\"gameState\": \"test\"}", result);
        
        verify(gameSnapshotRepository, times(1)).findFirstByMatchIdOrderByTimestampDesc(1L);
    }

    @Test
    void getLatestSnapshot_NotFound_ReturnsNull() {
        // Given
        when(gameSnapshotRepository.findFirstByMatchIdOrderByTimestampDesc(1L))
                .thenReturn(Optional.empty());

        // When
        String result = gamePersistenceService.getLatestSnapshot(1L);

        // Then
        assertNull(result);
        
        verify(gameSnapshotRepository, times(1)).findFirstByMatchIdOrderByTimestampDesc(1L);
    }
}