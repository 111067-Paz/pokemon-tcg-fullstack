package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.GameLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data repository for {@link GameLogEntity}.
 */
@Repository
public interface GameLogRepository extends JpaRepository<GameLogEntity, Long> {

    /**
     * Find game logs by match ID.
     * @param matchId the match ID
     * @return list of game log entries for the match
     */
    List<GameLogEntity> findByMatchIdOrderByTimestampAsc(Long matchId);
}
