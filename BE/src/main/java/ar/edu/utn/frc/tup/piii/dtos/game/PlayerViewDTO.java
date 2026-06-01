package ar.edu.utn.frc.tup.piii.dtos.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import java.util.List;

public record PlayerViewDTO(
    Long userId,
    List<CardDTO> hand,
    int deckSize,
    int prizeCardsCount,
    List<CardDTO> discardPile,
    PokemonInPlayDTO activePokemon,
    List<PokemonInPlayDTO> bench,
    int mulliganCount
) {}
