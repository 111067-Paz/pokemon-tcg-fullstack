package ar.edu.utn.frc.tup.piii.dtos.response;

public record DeckCardDTO(
        Long id,
        String cardApiId,
        String cardName,
        int quantity
) {}
