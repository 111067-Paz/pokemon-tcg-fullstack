package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@Tag("unit")
@DisplayName("RankingServiceImpl")
class RankingServiceImplTest {

    @Mock
    private MatchRepository matchRepository;

    @InjectMocks
    private RankingServiceImpl rankingService;

    @Test
    @DisplayName("getRanking returns an empty list when there are no finished matches")
    void getRanking_whenNoFinishedMatches_returnsEmptyList() {
        // GIVEN
        when(matchRepository.findAllFinishedWithPlayers()).thenReturn(List.of());

        // WHEN
        List<RankingEntryDTO> result = rankingService.getRanking();

        // THEN
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getRanking excludes a player with fewer than 3 games played (below the minimum threshold)")
    void getRanking_whenPlayerHasFewerThanThreeGames_excludesPlayer() {
        // GIVEN
        User alice = user(1L, "alice");
        User bob = user(2L, "bob");
        // alice plays only 2 matches, winning both — would be 100% but shouldn't qualify
        when(matchRepository.findAllFinishedWithPlayers()).thenReturn(List.of(
                finishedMatch(alice, bob, alice),
                finishedMatch(alice, bob, alice)
        ));

        // WHEN
        List<RankingEntryDTO> result = rankingService.getRanking();

        // THEN
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getRanking includes a player at exactly 3 games played (the minimum threshold boundary)")
    void getRanking_whenPlayerHasExactlyThreeGames_includesPlayer() {
        // GIVEN
        User alice = user(1L, "alice");
        User bob = user(2L, "bob");
        when(matchRepository.findAllFinishedWithPlayers()).thenReturn(List.of(
                finishedMatch(alice, bob, alice),
                finishedMatch(alice, bob, alice),
                finishedMatch(alice, bob, bob)
        ));

        // WHEN
        List<RankingEntryDTO> result = rankingService.getRanking();

        // THEN
        assertEquals(2, result.size());
        RankingEntryDTO aliceEntry = result.stream().filter(e -> e.getUsername().equals("alice")).findFirst().orElseThrow();
        assertEquals(3, aliceEntry.getGamesPlayed());
        assertEquals(2, aliceEntry.getWins());
        assertEquals(2.0 / 3.0, aliceEntry.getWinRate(), 0.0001);
    }

    @Test
    @DisplayName("getRanking orders players by win rate descending")
    void getRanking_ordersByWinRateDescending() {
        // GIVEN
        User alice = user(1L, "alice"); // 1/3 wins
        User bob = user(2L, "bob");     // 2/3 wins
        when(matchRepository.findAllFinishedWithPlayers()).thenReturn(List.of(
                finishedMatch(alice, bob, alice),
                finishedMatch(alice, bob, bob),
                finishedMatch(alice, bob, bob)
        ));

        // WHEN
        List<RankingEntryDTO> result = rankingService.getRanking();

        // THEN
        assertEquals("bob", result.get(0).getUsername());
        assertEquals(1, result.get(0).getPosition());
        assertEquals("alice", result.get(1).getUsername());
        assertEquals(2, result.get(1).getPosition());
    }

    @Test
    @DisplayName("getRanking breaks a win-rate tie by total wins (more wins ranks higher at the same rate)")
    void getRanking_whenWinRateTied_breaksTieByTotalWins() {
        // GIVEN: alice 3/6 (50%, 3 wins) and bob 2/4 (50%, 2 wins) — same rate, alice has more wins
        User alice = user(1L, "alice");
        User bob = user(2L, "bob");
        User opponent = user(3L, "opponent");
        when(matchRepository.findAllFinishedWithPlayers()).thenReturn(List.of(
                finishedMatch(alice, opponent, alice),
                finishedMatch(alice, opponent, opponent),
                finishedMatch(alice, opponent, alice),
                finishedMatch(alice, opponent, opponent),
                finishedMatch(alice, opponent, alice),
                finishedMatch(alice, opponent, opponent),
                finishedMatch(bob, opponent, bob),
                finishedMatch(bob, opponent, opponent),
                finishedMatch(bob, opponent, bob),
                finishedMatch(bob, opponent, opponent)
        ));

        // WHEN
        List<RankingEntryDTO> result = rankingService.getRanking();

        // THEN
        int aliceIndex = indexOfUsername(result, "alice");
        int bobIndex = indexOfUsername(result, "bob");
        assertTrue(aliceIndex < bobIndex, "alice (3 wins at 50%) should rank above bob (2 wins at 50%)");
    }

    @Test
    @DisplayName("getRanking breaks a win-rate AND wins tie alphabetically by username")
    void getRanking_whenWinRateAndWinsTied_breaksTieByUsername() {
        // GIVEN: alice and bob both 2/4 (50%, 2 wins) — fully tied, alphabetical order decides
        User alice = user(1L, "alice");
        User bob = user(2L, "bob");
        User opponent = user(3L, "opponent");
        when(matchRepository.findAllFinishedWithPlayers()).thenReturn(List.of(
                finishedMatch(alice, opponent, alice),
                finishedMatch(alice, opponent, opponent),
                finishedMatch(alice, opponent, alice),
                finishedMatch(alice, opponent, opponent),
                finishedMatch(bob, opponent, bob),
                finishedMatch(bob, opponent, opponent),
                finishedMatch(bob, opponent, bob),
                finishedMatch(bob, opponent, opponent)
        ));

        // WHEN
        List<RankingEntryDTO> result = rankingService.getRanking();

        // THEN
        int aliceIndex = indexOfUsername(result, "alice");
        int bobIndex = indexOfUsername(result, "bob");
        assertTrue(aliceIndex < bobIndex, "alice should rank above bob alphabetically when fully tied");
    }

    private int indexOfUsername(List<RankingEntryDTO> result, String username) {
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i).getUsername().equals(username)) {
                return i;
            }
        }
        throw new AssertionError("username not found in ranking: " + username);
    }

    @Test
    @DisplayName("getRanking treats a SUDDEN_DEATH draw (no winner) as a played game with no win for either player")
    void getRanking_whenMatchHasNoWinner_countsAsPlayedButNotWon() {
        // GIVEN
        User alice = user(1L, "alice");
        User bob = user(2L, "bob");
        when(matchRepository.findAllFinishedWithPlayers()).thenReturn(List.of(
                finishedMatch(alice, bob, alice),
                finishedMatch(alice, bob, bob),
                finishedMatch(alice, bob, null) // sudden death draw
        ));

        // WHEN
        List<RankingEntryDTO> result = rankingService.getRanking();

        // THEN
        RankingEntryDTO aliceEntry = result.stream().filter(e -> e.getUsername().equals("alice")).findFirst().orElseThrow();
        assertEquals(3, aliceEntry.getGamesPlayed());
        assertEquals(1, aliceEntry.getWins());
    }

    private User user(Long id, String username) {
        User user = new User(username, username + "@test.com", "hash");
        user.setId(id);
        return user;
    }

    private MatchEntity finishedMatch(User player1, User player2, User winner) {
        MatchEntity match = new MatchEntity();
        match.setPlayer1(player1);
        match.setPlayer2(player2);
        match.setWinner(winner);
        return match;
    }
}
