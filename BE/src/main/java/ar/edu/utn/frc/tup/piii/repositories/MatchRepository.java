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
}
