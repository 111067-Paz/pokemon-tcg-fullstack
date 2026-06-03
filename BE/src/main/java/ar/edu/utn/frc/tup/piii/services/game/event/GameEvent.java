package ar.edu.utn.frc.tup.piii.services.game.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a game event that occurred in the rule engine.
 * Used to record immutable auditing and notify clients via WebSocket.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameEvent {
    private String type;
    private String message;
    private Long playerId;
}
