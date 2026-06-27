package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import java.time.LocalDateTime;

/**
 * DTO for listing available matches in the lobby.
 *
 * <p>Displays basic information about available matches without
 * exposing sensitive details about the match participants.</p>
 */
public record LobbyMatchDTO(
    Long id,
    MatchStatus status,
    Long player1Id,
    String player1Username,
    LocalDateTime createdAt,
    String name
) {
}
