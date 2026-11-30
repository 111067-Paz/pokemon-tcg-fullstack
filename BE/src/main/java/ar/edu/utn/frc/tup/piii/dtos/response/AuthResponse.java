package ar.edu.utn.frc.tup.piii.dtos.response;

/**
 * Response DTO returned upon successful login or registration.
 * Contains the JWT bearer token to be sent in the {@code Authorization: Bearer <token>} header.
 */
public record AuthResponse(
        String token,
        Long userId,
        String username,
        String email
) {}
