package ar.edu.utn.frc.tup.piii.services.mapper;

import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.mappers.MatchMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MatchMapperTest {

    private MatchMapper mapper;
    private MatchEntity entity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private User player1;
    private User player2;
    private Deck deck1;
    private Deck deck2;

    @BeforeEach
    void setUp() {
        mapper = new MatchMapper();
        createdAt = LocalDateTime.of(2024, 1, 15, 10, 30, 0);
        updatedAt = LocalDateTime.of(2024, 1, 15, 10, 35, 0);

        player1 = new User("player1", "p1@test.com", "hash");
        player1.setId(10L);
        player2 = new User("player2", "p2@test.com", "hash");
        player2.setId(20L);

        deck1 = new Deck("deck1", "test", player1);
        deck1.setId(100L);
        deck2 = new Deck("deck2", "test", player2);
        deck2.setId(200L);

        entity = new MatchEntity();
        entity.setId(1L);
        entity.setStatus(MatchStatus.WAITING);
        entity.setPlayer1(player1);
        entity.setPlayer2(player2);
        entity.setDeck1(deck1);
        entity.setDeck2(deck2);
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
        assertEquals("player1", result.player1Username());
        assertEquals(20L, result.player2Id());
        assertEquals("player2", result.player2Username());
        assertEquals(100L, result.deck1Id());
        assertEquals(200L, result.deck2Id());
        assertEquals(createdAt, result.createdAt());
        assertEquals(updatedAt, result.updatedAt());
    }

    @Test
    void toDTO_WithNullPlayer2AndDeck2() {
        // Given
        MatchEntity nullEntity = new MatchEntity();
        nullEntity.setId(2L);
        nullEntity.setStatus(MatchStatus.SETUP);
        nullEntity.setPlayer1(player1);
        nullEntity.setPlayer2(null);
        nullEntity.setDeck1(deck1);
        nullEntity.setDeck2(null);
        nullEntity.setCreatedAt(null);
        nullEntity.setUpdatedAt(null);

        // When
        MatchDTO result = mapper.toDTO(nullEntity);

        // Then
        assertNotNull(result);
        assertEquals(2L, result.id());
        assertEquals(MatchStatus.SETUP, result.status());
        assertEquals(10L, result.player1Id());
        assertEquals("player1", result.player1Username());
        assertNull(result.player2Id());
        assertNull(result.player2Username());
        assertEquals(100L, result.deck1Id());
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
        assertEquals("player1", result.player1Username());
        assertEquals(createdAt, result.createdAt());
    }

    @Test
    void toLobbyDTO_WithNullPlayer1() {
        // Given
        MatchEntity nullEntity = new MatchEntity();
        nullEntity.setId(3L);
        nullEntity.setStatus(MatchStatus.FINISHED);
        nullEntity.setPlayer1(null);
        nullEntity.setCreatedAt(null);

        // When
        LobbyMatchDTO result = mapper.toLobbyDTO(nullEntity);

        // Then
        assertNotNull(result);
        assertEquals(3L, result.id());
        assertEquals(MatchStatus.FINISHED, result.status());
        assertNull(result.player1Id());
        assertNull(result.player1Username());
        assertNull(result.createdAt());
    }

    @Test
    void toLobbyDTO_DoesNotIncludePlayer2OrDeckInfo() {
        // When
        LobbyMatchDTO result = mapper.toLobbyDTO(entity);

        // Then — LobbyMatchDTO only has id, status, player1Id, player1Username, createdAt
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status());
        assertEquals(10L, result.player1Id());
        assertEquals("player1", result.player1Username());
        assertEquals(createdAt, result.createdAt());
    }

    @Test
    void toDTO_ExtractsIdsFromEntityRelationships() {
        // Given — verify IDs are extracted from entity relationships, not stored directly
        User customPlayer = new User("custom", "custom@test.com", "hash");
        customPlayer.setId(Long.MAX_VALUE);
        Deck customDeck = new Deck("custom", "test", customPlayer);
        customDeck.setId(Long.MAX_VALUE);

        entity.setPlayer1(customPlayer);
        entity.setPlayer2(customPlayer);
        entity.setDeck1(customDeck);
        entity.setDeck2(customDeck);

        // When
        MatchDTO result = mapper.toDTO(entity);

        // Then
        assertEquals(Long.MAX_VALUE, result.player1Id());
        assertEquals(Long.MAX_VALUE, result.player2Id());
        assertEquals(Long.MAX_VALUE, result.deck1Id());
        assertEquals(Long.MAX_VALUE, result.deck2Id());
        assertEquals("custom", result.player1Username());
        assertEquals("custom", result.player2Username());
    }
}
