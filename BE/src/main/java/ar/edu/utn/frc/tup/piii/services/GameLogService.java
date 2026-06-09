package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.GameLogEntryDTO;

import java.util.List;

/**
 * Service for managing game logs.
 */
public interface GameLogService {

    /**
     * Log a game action.
     *
     * @param matchId the match ID
     * @param turnNumber the match turn number
     * @param actionType the action type
     * @param playerId the player ID (can be null)
     * @param payloadJson the payload json
     * @param description the action description
     */
    void logAction(Long matchId, Integer turnNumber, ar.edu.utn.frc.tup.piii.enums.GameActionType actionType, Long playerId, String payloadJson, String description);

    /**
     * Get all game logs for a match.
     *
     * @param matchId the match ID
     * @return list of game log entries
     */
    List<GameLogEntryDTO> getLogsForMatch(Long matchId);
}