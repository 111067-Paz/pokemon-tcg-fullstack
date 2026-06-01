package ar.edu.utn.frc.tup.piii.dtos.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import java.util.List;

public record OpponentViewDTO(
    Long userId,
    int handSize,
    int deckSize,
    int prizeCardsCount,
    List<CardDTO> discardPile,
    PokemonInPlayDTO activePokemon,
    List<PokemonInPlayDTO> bench,
    int mulliganCount
) {}
