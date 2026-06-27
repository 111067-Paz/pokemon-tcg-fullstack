package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.CreateMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.JoinMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.MatchHistoryEntryDTO;

import java.util.List;

/**
 * Service for managing matches.
 * 
 * <p>This service handles all operations related to creating, joining, and retrieving match information.
 * It acts as an intermediary between the controller layer and the repository layer.</p>
 * 
 *
 */
public interface MatchService {

    /**
     * Create a new match.
     *
     * @param userId the authenticated user ID
     * @param request the create match request
     * @return the created match DTO
     */
    MatchDTO createMatch(Long userId, CreateMatchRequest request);

    /**
     * Join an existing match.
     *
     * @param matchId the match ID
     * @param userId the authenticated user ID
     * @param request the join match request
     * @return the updated match DTO
     */
    MatchDTO joinMatch(Long matchId, Long userId, JoinMatchRequest request);

    /**
     * Get match details by ID.
     *
     * @param matchId the match ID
     * @return the match DTO
     */
    MatchDTO getMatch(Long matchId);

    /**
     * Get all available matches in the lobby.
     *
     * @return list of available matches
     */
    List<LobbyMatchDTO> getAvailableMatches();

    /**
     * Delete an empty match (cancel match creation).
     *
     * @param matchId the match ID
     * @param userId the authenticated user ID (host)
     */
    void deleteMatch(Long matchId, Long userId);

    /**
     * Get a user's finished match history, most recent first.
     *
     * @param userId the authenticated user ID
     * @return the user's match history, with result resolved from their own perspective
     */
    List<MatchHistoryEntryDTO> getMatchHistory(Long userId);

    /**
     * Get current matches for a specific user (status is SETUP or ACTIVE).
     * @param userId the user ID
     * @return list of current matches
     */
    List<MatchDTO> getCurrentMatches(Long userId);
}

