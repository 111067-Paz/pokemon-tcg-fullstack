package ar.edu.utn.frc.tup.piii.dtos.request;

import lombok.Data;
import lombok.Getter;

/** Represents a card entry inside a deck request. */
public record DeckCardRequest(
        String cardApiId,   // External pokemontcg.io card ID, e.g. "xy1-1"
        String cardName,    // Human-readable card name for display without joining
        int quantity        // 1-4 copies (unlimited for Basic Energy), validated by DeckValidatorService
) {}
