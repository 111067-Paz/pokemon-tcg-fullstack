package ar.edu.utn.frc.tup.piii.dtos.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Request DTO used to partially update a player profile (null fields remain unchanged).
 */
public record UpdateUserRequest(
        @Size(min = 3, max = 20, message = "Username must be between 3 and 20 characters")
        String username,
        @Email(message = "Email must be a valid email address")
        String email,
        @Size(min = 5, message = "Password must be at least 5 characters")
        String password
) {}
