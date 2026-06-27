package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import java.time.LocalDateTime;

/**
 * Response DTO representing a match.
 *
 * <p>Exposes player and deck IDs extracted from JPA relationships,
 * plus player usernames for display convenience.</p>
 */
public record MatchDTO(
    Long id,
    MatchStatus status,
    Long player1Id,
    String player1Username,
    Long player2Id,
    String player2Username,
    Long deck1Id,
    Long deck2Id,
    boolean player1Ready,
    boolean player2Ready,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    String name
) {
}
