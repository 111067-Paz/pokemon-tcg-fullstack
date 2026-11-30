package ar.edu.utn.frc.tup.piii.dtos.response;

import java.time.LocalDateTime;
import java.util.List;

/** Complete deck details including all associated cards. */
public record DeckResponse(
        Long id,
        String name,
        String description,
        Long ownerId,
        String ownerUsername,
        int totalCards,           // Total number of cards across all entries
        boolean isValid,          // Whether the deck satisfies deck validation rules
        List<DeckCardDTO> cards,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
