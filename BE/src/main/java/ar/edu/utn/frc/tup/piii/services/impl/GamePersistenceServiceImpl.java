package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.entities.GameSnapshotEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameSnapshotRepository;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Implementation of GamePersistenceService.
 */
@Service
public class GamePersistenceServiceImpl implements GamePersistenceService {

    private final GameSnapshotRepository gameSnapshotRepository;

    public GamePersistenceServiceImpl(GameSnapshotRepository gameSnapshotRepository) {
        this.gameSnapshotRepository = gameSnapshotRepository;
    }

    @Override
    public void saveSnapshot(Long matchId, String snapshotJson) {
        Optional<GameSnapshotEntity> latestSnapshot = gameSnapshotRepository.findFirstByMatchIdOrderByTimestampDesc(matchId);
        if (latestSnapshot.isPresent()) {
            GameSnapshotEntity snapshotEntity = latestSnapshot.get();
            snapshotEntity.setSnapshotData(snapshotJson);
            gameSnapshotRepository.save(snapshotEntity);
        } else {
            GameSnapshotEntity snapshotEntity = new GameSnapshotEntity();
            snapshotEntity.setMatchId(matchId);
            snapshotEntity.setSnapshotData(snapshotJson);
            gameSnapshotRepository.save(snapshotEntity);
        }
    }

    @Override
    public String getLatestSnapshot(Long matchId) {
        Optional<GameSnapshotEntity> latestSnapshot = gameSnapshotRepository.findFirstByMatchIdOrderByTimestampDesc(matchId);
        return latestSnapshot.map(GameSnapshotEntity::getSnapshotData).orElse(null);
    }
}