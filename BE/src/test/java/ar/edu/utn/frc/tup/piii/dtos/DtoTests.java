package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchDTOTest {

    @Test
    void testMatchDTOConstructor() {
        MatchDTO matchDTO = new MatchDTO(1L, MatchStatus.WAITING, 1L, "player1", 2L, "player2", 1L, 2L, false, false, null, null, "Test Match");
        
        assertEquals(1L, matchDTO.id());
        assertEquals(MatchStatus.WAITING, matchDTO.status());
        assertEquals(1L, matchDTO.player1Id());
        assertEquals(2L, matchDTO.player2Id());
        assertEquals(1L, matchDTO.deck1Id());
        assertEquals(2L, matchDTO.deck2Id());
    }
}

class LobbyMatchDTOTest {

    @Test
    void testLobbyMatchDTOConstructor() {
        LobbyMatchDTO lobbyMatchDTO = new LobbyMatchDTO(1L, MatchStatus.WAITING, 1L, "player1", null, "Test Match");
        
        assertEquals(1L, lobbyMatchDTO.id());
        assertEquals(MatchStatus.WAITING, lobbyMatchDTO.status());
        assertEquals(1L, lobbyMatchDTO.player1Id());
    }
}

class GameLogEntryDTOTest {

    @Test
    void testGameLogEntryDTOConstructor() {
        GameLogEntryDTO gameLogEntryDTO = new GameLogEntryDTO(1L, 1L, 2, GameActionType.DRAW_CARD, 1L, "{\"action\":\"test\"}", "Player drew a card", null);
        
        assertEquals(1L, gameLogEntryDTO.id());
        assertEquals(1L, gameLogEntryDTO.matchId());
        assertEquals(2, gameLogEntryDTO.turnNumber());
        assertEquals(GameActionType.DRAW_CARD, gameLogEntryDTO.actionType());
        assertEquals(1L, gameLogEntryDTO.playerId());
        assertEquals("{\"action\":\"test\"}", gameLogEntryDTO.payloadJson());
        assertEquals("Player drew a card", gameLogEntryDTO.description());
    }
}