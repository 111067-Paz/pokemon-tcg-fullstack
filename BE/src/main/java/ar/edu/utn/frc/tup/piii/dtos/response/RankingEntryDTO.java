package ar.edu.utn.frc.tup.piii.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One row of the global leaderboard: a user's win rate among players who
 * have met the minimum-games-played threshold (see RankingServiceImpl).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RankingEntryDTO {
    private int position;
    private String username;
    private int gamesPlayed;
    private int wins;
    private double winRate;
}
