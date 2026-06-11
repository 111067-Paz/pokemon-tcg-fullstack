package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Exception thrown when a match cannot be joined because its status is not WAITING.
 */
public class MatchNotJoinableException extends RuntimeException {
    public MatchNotJoinableException(Long matchId) {
        super("Match with ID: " + matchId + " is not available to join");
    }
}
