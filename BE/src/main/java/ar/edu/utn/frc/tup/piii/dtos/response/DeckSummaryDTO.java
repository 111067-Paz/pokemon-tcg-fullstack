package ar.edu.utn.frc.tup.piii.dtos.response;

import java.time.LocalDateTime;

/** Vista liviana del mazo — sin cartas. Usada en listados. */
public record DeckSummaryDTO(
        Long id,
        String name,
        String description,
        int totalCards,
        boolean isValid,
        LocalDateTime createdAt
) {}
