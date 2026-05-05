package ar.edu.utn.frc.tup.piii.dtos.response;

import java.time.LocalDateTime;

// Versión liviana — se usa en listados sin cargar la lista de cartas
public record DeckSummaryDTO(
        Long id,
        String name,
        String description,
        int totalCards,
        boolean isValid,
        LocalDateTime createdAt
) {}
