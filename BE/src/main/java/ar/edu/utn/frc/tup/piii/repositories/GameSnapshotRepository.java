package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.GameSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data repository for {@link GameSnapshotEntity}.
 */
@Repository
public interface GameSnapshotRepository extends JpaRepository<GameSnapshotEntity, Long> {

    /**
     * Find the latest snapshot for a given match.
     * @param matchId the match ID
     * @return the latest snapshot, or empty if none exists
     */
    Optional<GameSnapshotEntity> findFirstByMatchIdOrderByTimestampDesc(Long matchId);
}
