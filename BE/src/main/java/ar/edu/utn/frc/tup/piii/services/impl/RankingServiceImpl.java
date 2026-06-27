package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.RankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Implementation of {@link RankingService}.
 *
 * <p>Aggregates every finished match in a single pass (each match counts as
 * one game played for both player1 and player2, and one win for the winner,
 * if any) instead of running a per-user query, since the dataset size for a
 * TCG match history is small enough that an in-memory pass is both simpler
 * and avoids a separate query per ranked player.</p>
 */
@Service
@RequiredArgsConstructor
public class RankingServiceImpl implements RankingService {

    // Below this many finished matches, a player's win rate is statistically
    // meaningless (e.g. 1 win in 1 game = 100%) and would distort the top of
    // the leaderboard, so they're excluded from the ranking until they clear it.
    private static final int MIN_GAMES_FOR_RANKING = 3;

    private final MatchRepository matchRepository;

    @Override
    public List<RankingEntryDTO> getRanking() {
        Map<Long, PlayerStats> statsByUserId = new LinkedHashMap<>();

        for (MatchEntity match : matchRepository.findAllFinishedWithPlayers()) {
            recordGamePlayed(statsByUserId, match.getPlayer1());
            recordGamePlayed(statsByUserId, match.getPlayer2());
            if (match.getWinner() != null) {
                statsByUserId.get(match.getWinner().getId()).wins++;
            }
        }

        List<PlayerStats> ranked = statsByUserId.values().stream()
                .filter(stats -> stats.gamesPlayed >= MIN_GAMES_FOR_RANKING)
                .sorted(Comparator.comparingDouble(PlayerStats::winRate).reversed()
                        .thenComparing(Comparator.comparingInt((PlayerStats s) -> s.wins).reversed())
                        .thenComparing(stats -> stats.username))
                .collect(Collectors.toList());

        List<RankingEntryDTO> result = new ArrayList<>(ranked.size());
        for (int i = 0; i < ranked.size(); i++) {
            PlayerStats stats = ranked.get(i);
            result.add(RankingEntryDTO.builder()
                    .position(i + 1)
                    .username(stats.username)
                    .gamesPlayed(stats.gamesPlayed)
                    .wins(stats.wins)
                    .winRate(stats.winRate())
                    .build());
        }
        return result;
    }

    private void recordGamePlayed(Map<Long, PlayerStats> statsByUserId, User player) {
        statsByUserId.computeIfAbsent(player.getId(), id -> new PlayerStats(player.getUsername())).gamesPlayed++;
    }

    private static final class PlayerStats {
        private final String username;
        private int gamesPlayed;
        private int wins;

        private PlayerStats(String username) {
            this.username = username;
        }

        private double winRate() {
            return gamesPlayed == 0 ? 0.0 : (double) wins / gamesPlayed;
        }
    }
}
