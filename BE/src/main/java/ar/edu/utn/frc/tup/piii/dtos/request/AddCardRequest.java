package ar.edu.utn.frc.tup.piii.dtos.request;

// Agrega o actualiza la cantidad de una sola carta en un mazo existente
public record AddCardRequest(
        String cardApiId,
        String cardName,
        int quantity
) {}
