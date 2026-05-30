package ar.edu.utn.frc.tup.piii.dtos.response;

import java.time.LocalDateTime;

// ── UserDTO ────────────────────────────────────────────────────────
// Nunca expone passwordHash
public record UserDTO(
        Long id,
        String username,
        String email,
        boolean isActive,
        LocalDateTime createdAt
) {}
