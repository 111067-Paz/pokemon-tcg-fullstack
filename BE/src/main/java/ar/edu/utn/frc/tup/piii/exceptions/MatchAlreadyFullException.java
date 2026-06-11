package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Exception thrown when a match is already full and cannot accept another player.
 */
public class MatchAlreadyFullException extends RuntimeException {
    public MatchAlreadyFullException(Long matchId) {
        super("Match with ID: " + matchId + " is already full");
    }
}
