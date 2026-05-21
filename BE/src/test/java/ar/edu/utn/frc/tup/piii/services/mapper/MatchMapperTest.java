package ar.edu.utn.frc.tup.piii.services.mapper;

import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MatchMapperTest {

    private MatchMapper mapper;
    private MatchEntity entity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @BeforeEach
    void setUp() {
        mapper = new MatchMapper();
        createdAt = LocalDateTime.of(2024, 1, 15, 10, 30, 0);
        updatedAt = LocalDateTime.of(2024, 1, 15, 10, 35, 0);
        
        entity = new MatchEntity();
        entity.setId(1L);
        entity.setStatus(MatchStatus.WAITING);
        entity.setPlayer1Id(10L);
        entity.setPlayer2Id(20L);
        entity.setDeck1Id(100L);
        entity.setDeck2Id(200L);
        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);
    }

    @Test
    void toDTO_Success() {
        // When
        MatchDTO result = mapper.toDTO(entity);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status());
        assertEquals(10L, result.player1Id());
        assertEquals(20L, result.player2Id());
        assertEquals(100L, result.deck1Id());
        assertEquals(200L, result.deck2Id());
        assertEquals(createdAt, result.createdAt());
        assertEquals(updatedAt, result.updatedAt());
    }

    @Test
    void toDTO_WithNullFields() {
        // Given
        MatchEntity nullEntity = new MatchEntity();
        nullEntity.setId(2L);
        nullEntity.setStatus(MatchStatus.SETUP);
        nullEntity.setPlayer1Id(30L);
        nullEntity.setPlayer2Id(null);
        nullEntity.setDeck1Id(300L);
        nullEntity.setDeck2Id(null);
        nullEntity.setCreatedAt(null);
        nullEntity.setUpdatedAt(null);

        // When
        MatchDTO result = mapper.toDTO(nullEntity);

        // Then
        assertNotNull(result);
        assertEquals(2L, result.id());
        assertEquals(MatchStatus.SETUP, result.status());
        assertEquals(30L, result.player1Id());
        assertNull(result.player2Id());
        assertEquals(300L, result.deck1Id());
        assertNull(result.deck2Id());
        assertNull(result.createdAt());
        assertNull(result.updatedAt());
    }

    @Test
    void toDTO_WithDifferentMatchStatus() {
        // Given
        entity.setStatus(MatchStatus.ACTIVE);

        // When
        MatchDTO result = mapper.toDTO(entity);

        // Then
        assertEquals(MatchStatus.ACTIVE, result.status());
    }

    @Test
    void toLobbyDTO_Success() {
        // When
        LobbyMatchDTO result = mapper.toLobbyDTO(entity);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status());
        assertEquals(10L, result.player1Id());
        assertEquals(createdAt, result.createdAt());
    }

    @Test
    void toLobbyDTO_WithNullFields() {
        // Given
        MatchEntity nullEntity = new MatchEntity();
        nullEntity.setId(3L);
        nullEntity.setStatus(MatchStatus.FINISHED);
        nullEntity.setPlayer1Id(null);
        nullEntity.setCreatedAt(null);

        // When
        LobbyMatchDTO result = mapper.toLobbyDTO(nullEntity);

        // Then
        assertNotNull(result);
        assertEquals(3L, result.id());
        assertEquals(MatchStatus.FINISHED, result.status());
        assertNull(result.player1Id());
        assertNull(result.createdAt());
    }

    @Test
    void toLobbyDTO_DoesNotIncludePlayer2OrDeckInfo() {
        // Given
        entity.setPlayer2Id(999L);
        entity.setDeck1Id(888L);
        entity.setDeck2Id(777L);

        // When
        LobbyMatchDTO result = mapper.toLobbyDTO(entity);

        // Then - LobbyMatchDTO should only have id, status, player1Id, createdAt
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status());
        assertEquals(createdAt, result.createdAt());
        // Verify that player2Id and deck info are NOT in LobbyMatchDTO (by design)
    }

    @Test
    void toDTO_PreservesAllFieldValues() {
        // Given
        entity.setId(Long.MAX_VALUE);
        entity.setPlayer1Id(Long.MAX_VALUE);
        entity.setPlayer2Id(Long.MAX_VALUE);
        entity.setDeck1Id(Long.MAX_VALUE);
        entity.setDeck2Id(Long.MAX_VALUE);

        // When
        MatchDTO result = mapper.toDTO(entity);

        // Then
        assertEquals(Long.MAX_VALUE, result.id());
        assertEquals(Long.MAX_VALUE, result.player1Id());
        assertEquals(Long.MAX_VALUE, result.player2Id());
        assertEquals(Long.MAX_VALUE, result.deck1Id());
        assertEquals(Long.MAX_VALUE, result.deck2Id());
    }
}
