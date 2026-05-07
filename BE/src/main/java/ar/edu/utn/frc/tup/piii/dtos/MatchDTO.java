package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import java.time.LocalDateTime;

/**
 * Response DTO representing a match.
 * 
 * <p>This DTO is used to transfer match information between the backend and frontend.
 * It contains all necessary information about a match while avoiding exposure of
 * internal entity details.</p>
 * 
 * <p>TODO: Update fields when User/Deck entities are implemented to include proper entity references</p>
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
