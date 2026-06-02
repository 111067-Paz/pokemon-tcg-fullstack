package ar.edu.utn.frc.tup.piii.dtos.request;

public record LoginRequest(
        String email,
        String password
) {}