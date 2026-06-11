package ar.edu.utn.frc.tup.piii.services;

/**
 * Service for managing game state persistence.
 */
public interface GamePersistenceService {

    /**
     * Save a game snapshot.
     *
     * @param matchId the match ID
     * @param snapshotJson the JSON representation of the game state
     */
    void saveSnapshot(Long matchId, String snapshotJson);

    /**
     * Get the latest snapshot for a match.
     *
     * @param matchId the match ID
     * @return the latest snapshot JSON, or null if none exists
     */
    String getLatestSnapshot(Long matchId);
}