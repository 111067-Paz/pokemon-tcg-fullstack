package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import java.time.LocalDateTime;

/**
 * DTO for listing available matches in the lobby.
 * 
 * <p>This DTO is used to display basic information about available matches in the lobby
 * without exposing sensitive details about the match participants.</p>
 * 
 * <p>TODO: Update fields when User/Deck entities are implemented to include proper entity references</p>
 */
public record LobbyMatchDTO(
    Long id,
    MatchStatus status,
    Long player1Id,
    LocalDateTime createdAt
) {
}
