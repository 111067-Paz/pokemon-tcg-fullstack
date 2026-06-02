package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.time.LocalDateTime;

/**
 * DTO representing a single entry in the game log.
 */
public record GameLogEntryDTO(
    Long id,
    Long matchId,
    GameActionType actionType,
    Long playerId,
    String description,
    LocalDateTime timestamp
) {
}
