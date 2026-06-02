package ar.edu.utn.frc.tup.piii.dtos.request;

/**
 * DTO de registro de jugador — Member 2 (lucho).
 * Usado en POST /api/players para crear un jugador nuevo.
 * La password llega en texto plano y se hashea con BCrypt en UserService.
 */
public record CreateUserRequest(
        String username,
        String email,
        String password
) {}
