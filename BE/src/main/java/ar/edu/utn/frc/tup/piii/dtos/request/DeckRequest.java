package ar.edu.utn.frc.tup.piii.dtos.request;

import java.util.List;

// ── DeckRequest ────────────────────────────────────────────────────
// Usado para crear O actualizar un mazo completo.
// Las validaciones (60 cartas, max 4 copias, etc.) las hace Member 3.
public record DeckRequest(
        String name,
        String description,          // opcional
        List<DeckCardRequest> cards  // puede llegar vacía al crear el mazo
) {}
