package ar.edu.utn.frc.tup.piii.services.game;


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
    private List<CardInstance> hand = new ArrayList<>();
    private Deque<CardInstance> deck = new ArrayDeque<>();
    private List<CardInstance> discardPile = new ArrayList<>();
    private List<CardInstance> prizeCards = new ArrayList<>();
    private PokemonInPlay activePokemon;
    private List<PokemonInPlay> bench = new ArrayList<>();
    private int mulliganCount;
    private int pendingMulliganBonusDraws;
    private boolean supporterBlocked;
        //TODO: REVISAR  TEMPORAL PARA QUE NO ROMPA
    public void takePrizeCards(int count) {
        for (int i = 0; i < count; i++) {
            if (!prizeCards.isEmpty()) {
                hand.add(prizeCards.remove(0));
            }
        }
    }
}
