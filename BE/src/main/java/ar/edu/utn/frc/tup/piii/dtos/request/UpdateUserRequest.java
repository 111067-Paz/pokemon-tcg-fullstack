package ar.edu.utn.frc.tup.piii.dtos.request;

public record UpdateUserRequest(
        String username,   // null = no cambiar
        String email,      // null = no cambiar
        String password    // null = no cambiar
) {}
