package ar.edu.utn.frc.tup.piii.dtos.response;

import java.time.LocalDateTime;
import java.util.List;

// ── DeckResponse ───────────────────────────────────────────────────
/** Mazo completo con todas sus cartas. */
public record DeckResponse(
        Long id,
        String name,
        String description,
        Long ownerId,
        String ownerUsername,
        int totalCards,           // suma de quantities
        boolean isValid,          // Member 3 actualiza este flag
        List<DeckCardDTO> cards,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
