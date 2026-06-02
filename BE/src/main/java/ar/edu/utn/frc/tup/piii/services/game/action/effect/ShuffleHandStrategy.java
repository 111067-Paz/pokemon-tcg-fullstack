package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Strategy to handle hand shuffling effects (e.g., Shauna).
 */
@Component
public class ShuffleHandStrategy implements CardEffectStrategy {

    private static final int SHAUNA_DRAW_COUNT = 5;

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        // Move hand cards back to deck
        List<CardInstance> handCards = new ArrayList<>(player.getHand());
        player.getHand().clear();
        player.getDeck().addAll(handCards);

        // Shuffle deck
        List<CardInstance> deckList = new ArrayList<>(player.getDeck());
        Collections.shuffle(deckList);
        player.getDeck().clear();
        player.getDeck().addAll(deckList);

        // Draw 5 cards
        for (int i = 0; i < SHAUNA_DRAW_COUNT; i++) {
            if (!player.getDeck().isEmpty()) {
                player.getHand().add(player.getDeck().poll());
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Shauna".equalsIgnoreCase(card.getName());
    }
}
