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
 * <p>This repository provides data access operations for MatchEntity objects including
 * basic CRUD operations and custom queries for match management.</p>
 * 
 * <p>TODO: Update query logic when User/Deck entities are implemented to handle proper relationships</p>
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
     * Find matches where player2Id is null (available to join).
     * @return list of available matches
     */
    @Query("SELECT m FROM MatchEntity m WHERE m.player2Id IS NULL AND m.status = 'WAITING'")
    List<MatchEntity> findAvailableMatches();
}
