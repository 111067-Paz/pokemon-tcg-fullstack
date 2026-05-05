package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import java.time.LocalDateTime;

/**
 * DTO for listing available matches in the lobby.
 */
public record LobbyMatchDTO(
    Long id,
    MatchStatus status,
    Long player1Id,
    LocalDateTime createdAt
) {
}
