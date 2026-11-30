package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Thrown when an authenticated player attempts to modify or deactivate another player's account.
 */
public class UserAccessDeniedException extends RuntimeException {

    public UserAccessDeniedException(Long userId) {
        super("You do not have permission to access or modify player with id: " + userId);
    }
}
