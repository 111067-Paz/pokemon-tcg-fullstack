package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle Delphox's "Mystical Fire" Ability:
 * draw cards until the player has 6 cards in hand.
 */
@Component
public class MysticalFireStrategy implements CardEffectStrategy {

    private static final int TARGET_HAND_SIZE = 6;

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();

        while (player.getHand().size() < TARGET_HAND_SIZE && !player.getDeck().isEmpty()) {
            CardInstance drawnCard = player.getDeck().poll();
            player.getHand().add(drawnCard);
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Delphox".equalsIgnoreCase(card.getName());
    }
}
