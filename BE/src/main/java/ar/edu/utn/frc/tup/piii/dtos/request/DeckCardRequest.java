package ar.edu.utn.frc.tup.piii.dtos.request;

import lombok.Data;
import lombok.Getter;

// Representa una carta dentro de un DeckRequest
public record DeckCardRequest(
        String cardApiId,   // ID de pokemontcg.io, ej: "xy1-1"
        String cardName,    // nombre legible para mostrar en respuestas sin join
        int quantity        // 1–4 (sin límite para Energía Básica) — Member 3 valida
) {}
