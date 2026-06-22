package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle card drawing effects (e.g., Tierno).
 */
@Component
public class DrawCardsStrategy implements CardEffectStrategy {

    private static final int TIERNO_DRAW_COUNT = 3;
    private static final int SYCAMORE_DRAW_COUNT = 7;

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        if ("Professor Sycamore".equalsIgnoreCase(card.getName())) {
            // Discard hand
            player.getDiscardPile().addAll(player.getHand());
            player.getHand().clear();

            for (int i = 0; i < SYCAMORE_DRAW_COUNT; i++) {
                if (!player.getDeck().isEmpty()) {
                    CardInstance drawnCard = player.getDeck().poll();
                    player.getHand().add(drawnCard);
                }
            }
        } else {
            // Tierno default draw 3
            for (int i = 0; i < TIERNO_DRAW_COUNT; i++) {
                if (!player.getDeck().isEmpty()) {
                    CardInstance drawnCard = player.getDeck().poll();
                    player.getHand().add(drawnCard);
                }
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && ("Tierno".equalsIgnoreCase(card.getName()) || "Professor Sycamore".equalsIgnoreCase(card.getName()));
    }
}
