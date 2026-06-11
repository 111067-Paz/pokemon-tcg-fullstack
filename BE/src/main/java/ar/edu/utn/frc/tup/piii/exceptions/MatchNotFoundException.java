package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Exception thrown when a match cannot be found.
 */
public class MatchNotFoundException extends RuntimeException {
    public MatchNotFoundException(Long matchId) {
        super("Match not found with ID: " + matchId);
    }
}
