package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayerState {
    private Long userId;
    private List<CardDTO> hand = new ArrayList<>();
    private Deque<CardDTO> deck = new ArrayDeque<>();
    private List<CardDTO> discardPile = new ArrayList<>();
    private List<CardDTO> prizeCards = new ArrayList<>();
    private PokemonInPlay activePokemon;
    private List<PokemonInPlay> bench = new ArrayList<>();
    private int mulliganCount;
}
