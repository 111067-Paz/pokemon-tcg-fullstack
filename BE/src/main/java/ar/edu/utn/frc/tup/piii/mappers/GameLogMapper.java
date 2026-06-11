package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.GameLogEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.GameLogEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for GameLogEntity to DTO.
 */
@Component
public class GameLogMapper {

    /**
     * Convert GameLogEntity to GameLogEntryDTO.
     *
     * @param entity the game log entity
     * @return the game log entry DTO
     */
    public GameLogEntryDTO toDTO(GameLogEntity entity) {
        return new GameLogEntryDTO(
                entity.getId(),
                entity.getMatchId(),
                entity.getTurnNumber(),
                entity.getActionType(),
                entity.getPlayerId(),
                entity.getPayloadJson(),
                entity.getDescription(),
                entity.getTimestamp()
        );
    }
}