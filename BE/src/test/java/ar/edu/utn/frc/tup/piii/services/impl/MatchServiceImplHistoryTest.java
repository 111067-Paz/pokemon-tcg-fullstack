package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.MatchHistoryEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.mappers.MatchMapper;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Focuses only on {@link MatchServiceImpl#getMatchHistory}, since it's the
 * only method covered by this class — the rest of MatchServiceImpl has no
 * existing test coverage to extend.
 */
@ExtendWith(MockitoExtension.class)
@Tag("unit")
@DisplayName("MatchServiceImpl.getMatchHistory")
class MatchServiceImplHistoryTest {

    private static final Long REQUESTING_USER_ID = 1L;
    private static final Long OPPONENT_ID = 2L;

    @Mock
    private MatchRepository matchRepository;
    @Mock
    private MatchMapper matchMapper;
    @Mock
    private UserService userService;
    @Mock
    private DeckService deckService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private MatchServiceImpl matchService;

    @Test
    @DisplayName("resolves WON when the requesting user is the winner")
    void getMatchHistory_whenRequestingUserWon_resolvesWon() {
        // GIVEN
        MatchEntity match = finishedMatch(REQUESTING_USER_ID, OPPONENT_ID, REQUESTING_USER_ID, VictoryType.PRIZES);
        when(matchRepository.findFinishedMatchesForUser(REQUESTING_USER_ID)).thenReturn(List.of(match));

        // WHEN
        List<MatchHistoryEntryDTO> history = matchService.getMatchHistory(REQUESTING_USER_ID);

        // THEN
        assertEquals(MatchHistoryEntryDTO.MatchResult.WON, history.get(0).getResult());
    }

    @Test
    @DisplayName("resolves LOST when the requesting user is not the winner")
    void getMatchHistory_whenOpponentWon_resolvesLost() {
        // GIVEN
        MatchEntity match = finishedMatch(REQUESTING_USER_ID, OPPONENT_ID, OPPONENT_ID, VictoryType.KNOCKOUT_NO_BENCH);
        when(matchRepository.findFinishedMatchesForUser(REQUESTING_USER_ID)).thenReturn(List.of(match));

        // WHEN
        List<MatchHistoryEntryDTO> history = matchService.getMatchHistory(REQUESTING_USER_ID);

        // THEN
        assertEquals(MatchHistoryEntryDTO.MatchResult.LOST, history.get(0).getResult());
    }

    @Test
    @DisplayName("resolves DRAW when the match has no winner (Sudden Death)")
    void getMatchHistory_whenNoWinner_resolvesDraw() {
        // GIVEN
        MatchEntity match = finishedMatch(REQUESTING_USER_ID, OPPONENT_ID, null, VictoryType.SUDDEN_DEATH);
        when(matchRepository.findFinishedMatchesForUser(REQUESTING_USER_ID)).thenReturn(List.of(match));

        // WHEN
        List<MatchHistoryEntryDTO> history = matchService.getMatchHistory(REQUESTING_USER_ID);

        // THEN
        assertEquals(MatchHistoryEntryDTO.MatchResult.DRAW, history.get(0).getResult());
    }

    @Test
    @DisplayName("resolves the opponent's username correctly when the requesting user is player2, not player1")
    void getMatchHistory_whenRequestingUserIsPlayer2_resolvesOpponentFromPlayer1() {
        // GIVEN: requesting user is player2 in this match, opponent is player1
        MatchEntity match = new MatchEntity();
        match.setId(99L);
        match.setPlayer1(user(OPPONENT_ID, "opponentName"));
        match.setPlayer2(user(REQUESTING_USER_ID, "me"));
        match.setWinner(user(REQUESTING_USER_ID, "me"));
        match.setVictoryType(VictoryType.DECK_OUT);
        match.setUpdatedAt(LocalDateTime.now());
        when(matchRepository.findFinishedMatchesForUser(REQUESTING_USER_ID)).thenReturn(List.of(match));

        // WHEN
        List<MatchHistoryEntryDTO> history = matchService.getMatchHistory(REQUESTING_USER_ID);

        // THEN
        assertEquals("opponentName", history.get(0).getOpponentUsername());
        assertEquals(MatchHistoryEntryDTO.MatchResult.WON, history.get(0).getResult());
    }

    private MatchEntity finishedMatch(Long player1Id, Long player2Id, Long winnerId, VictoryType victoryType) {
        MatchEntity match = new MatchEntity();
        match.setId(42L);
        match.setPlayer1(user(player1Id, "player1"));
        match.setPlayer2(user(player2Id, "opponent"));
        match.setWinner(winnerId == null ? null : user(winnerId, winnerId.equals(player1Id) ? "player1" : "opponent"));
        match.setVictoryType(victoryType);
        match.setUpdatedAt(LocalDateTime.now());
        return match;
    }

    private User user(Long id, String username) {
        User user = new User(username, username + "@test.com", "hash");
        user.setId(id);
        return user;
    }
}
