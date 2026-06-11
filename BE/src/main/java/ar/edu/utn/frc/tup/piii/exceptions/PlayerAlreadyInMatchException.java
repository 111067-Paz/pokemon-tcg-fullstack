package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Exception thrown when a player attempts to join a match they are already in.
 */
public class PlayerAlreadyInMatchException extends RuntimeException {
    public PlayerAlreadyInMatchException(Long playerId, Long matchId) {
        super("Player with ID: " + playerId + " is already in match with ID: " + matchId);
    }
}
