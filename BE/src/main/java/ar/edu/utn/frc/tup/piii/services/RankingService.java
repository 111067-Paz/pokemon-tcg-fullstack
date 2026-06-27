package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDTO;

import java.util.List;

/**
 * Service for the global player leaderboard.
 */
public interface RankingService {

    /**
     * Get the global ranking, ordered by win rate (descending), among
     * players who have played at least the minimum number of matches.
     *
     * @return the ranked list of players
     */
    List<RankingEntryDTO> getRanking();
}
