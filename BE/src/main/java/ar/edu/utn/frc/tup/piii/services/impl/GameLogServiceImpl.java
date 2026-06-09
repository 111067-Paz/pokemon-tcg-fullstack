package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.GameLogEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.GameLogEntity;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.repositories.GameLogRepository;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.mappers.GameLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of GameLogService.
 */
@Service
public class GameLogServiceImpl implements GameLogService {

    private final GameLogRepository gameLogRepository;
    private final GameLogMapper gameLogMapper;

    public GameLogServiceImpl(GameLogRepository gameLogRepository, GameLogMapper gameLogMapper) {
        this.gameLogRepository = gameLogRepository;
        this.gameLogMapper = gameLogMapper;
    }

    @Override
    public void logAction(Long matchId, Integer turnNumber, GameActionType actionType, Long playerId, String payloadJson, String description) {
        // Create a new game log entry
        GameLogEntity logEntry = new GameLogEntity();
        logEntry.setMatchId(matchId);
        logEntry.setTurnNumber(turnNumber);
        logEntry.setActionType(actionType);
        logEntry.setPlayerId(playerId);
        logEntry.setPayloadJson(payloadJson);
        logEntry.setDescription(description);
        
        // Save the log entry (immutable log)
        gameLogRepository.save(logEntry);
    }

    @Override
    public List<GameLogEntryDTO> getLogsForMatch(Long matchId) {
        return gameLogRepository.findByMatchIdOrderByTimestampAsc(matchId).stream()
                .map(gameLogMapper::toDTO)
                .collect(Collectors.toList());
    }
}