package ar.edu.utn.frc.tup.piii.dtos.response;

import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * One row of a player's match history: the requesting user's own result
 * ("WON"/"LOST"/"DRAW") against a named opponent, perspective-resolved so the
 * same finished match reads correctly for whichever player requested it.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchHistoryEntryDTO {
    private Long matchId;
    private String opponentUsername;
    private MatchResult result;
    private VictoryType victoryType;
    private LocalDateTime finishedAt;

    public enum MatchResult {
        WON,
        LOST,
        DRAW
    }
}
