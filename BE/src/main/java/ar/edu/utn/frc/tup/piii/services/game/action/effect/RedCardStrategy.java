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
 * Strategy to handle Red Card effect: Your opponent shuffles hand into deck and draws 4 cards.
 */
@Component
public class RedCardStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer2State() 
                : state.getPlayer1State();

        // Move hand cards back to deck
        List<CardInstance> handCards = new ArrayList<>(opponent.getHand());
        opponent.getHand().clear();
        opponent.getDeck().addAll(handCards);

        // Shuffle deck
        List<CardInstance> deckList = new ArrayList<>(opponent.getDeck());
        Collections.shuffle(deckList);
        opponent.getDeck().clear();
        opponent.getDeck().addAll(deckList);

        // Draw 4 cards
        for (int i = 0; i < 4; i++) {
            if (!opponent.getDeck().isEmpty()) {
                opponent.getHand().add(opponent.getDeck().poll());
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Red Card".equalsIgnoreCase(card.getName());
    }
}
