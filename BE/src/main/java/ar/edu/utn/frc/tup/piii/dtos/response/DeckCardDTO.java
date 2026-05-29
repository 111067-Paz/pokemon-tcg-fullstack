package ar.edu.utn.frc.tup.piii.dtos.response;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;

import java.util.List;

public record DeckCardDTO(
        Long id,
        String cardApiId,
        String cardName,
        String imageUrlSmall,
        CardSupertype supertype,
        List<String> subtypes,
        int quantity
) {}
