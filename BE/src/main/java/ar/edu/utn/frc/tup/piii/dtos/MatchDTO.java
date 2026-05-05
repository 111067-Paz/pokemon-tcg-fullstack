package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import java.time.LocalDateTime;

/**
 * Response DTO representing a match.
 */
public record MatchDTO(
    Long id,
    MatchStatus status,
    Long player1Id,
    Long player2Id,
    Long deck1Id,
    Long deck2Id,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
}
