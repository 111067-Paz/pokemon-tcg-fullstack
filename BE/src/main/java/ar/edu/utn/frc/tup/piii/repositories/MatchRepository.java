package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data repository for {@link MatchEntity}.
 *
 * <p>Provides data access operations for MatchEntity objects including
 * basic CRUD operations and custom queries for match management.</p>
 */
@Repository
public interface MatchRepository extends JpaRepository<MatchEntity, Long> {

    /**
     * Find matches by status.
     * @param status the match status
     * @return list of matches with the given status
     */
    List<MatchEntity> findByStatus(MatchStatus status);

    /**
     * Find matches where player2 is null (available to join) and created after cutoff.
     * @param cutoff the time cutoff
     * @return list of available matches
     */
    @Query("SELECT m FROM MatchEntity m WHERE m.player2 IS NULL AND m.status = 'WAITING' AND m.createdAt >= :cutoff")
    List<MatchEntity> findAvailableMatches(@Param("cutoff") java.time.LocalDateTime cutoff);

    /**
     * Find a user's finished matches, with player/winner already fetched to
     * avoid N+1 when mapping to a history DTO.
     * @param userId the user ID (as either player1 or player2)
     * @return finished matches for that user, most recent first
     */
    @Query("SELECT m FROM MatchEntity m " +
            "JOIN FETCH m.player1 JOIN FETCH m.player2 LEFT JOIN FETCH m.winner " +
            "WHERE m.status = 'FINISHED' AND (m.player1.id = :userId OR m.player2.id = :userId) " +
            "ORDER BY m.updatedAt DESC")
    List<MatchEntity> findFinishedMatchesForUser(@Param("userId") Long userId);

    /**
     * Find all finished matches with player/winner already fetched, for
     * ranking aggregation across all users.
     * @return all finished matches
     */
    @Query("SELECT m FROM MatchEntity m " +
            "JOIN FETCH m.player1 JOIN FETCH m.player2 LEFT JOIN FETCH m.winner " +
            "WHERE m.status = 'FINISHED'")
    List<MatchEntity> findAllFinishedWithPlayers();

    /**
     * Find active/setup matches for a specific user.
     * @param userId the user ID
     * @return list of current matches in SETUP or ACTIVE status
     */
    @Query("SELECT m FROM MatchEntity m " +
            "JOIN FETCH m.player1 LEFT JOIN FETCH m.player2 " +
            "WHERE m.status IN ('SETUP', 'ACTIVE') " +
            "AND (m.player1.id = :userId OR (m.player2 IS NOT NULL AND m.player2.id = :userId)) " +
            "ORDER BY m.updatedAt DESC")
    List<MatchEntity> findCurrentMatchesForUser(@Param("userId") Long userId);
}

