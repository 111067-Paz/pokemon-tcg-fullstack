package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.UUID;

/**
 * Strategy to handle Roller Skates effect: Flip a coin. If heads, draw 3 cards.
 */
@Component
public class RollerSkatesStrategy implements CardEffectStrategy {

    private final Random random = new Random();

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        boolean heads = random.nextBoolean();
        if (heads) {
            for (int i = 0; i < 3; i++) {
                if (!player.getDeck().isEmpty()) {
                    CardInstance drawnCard = player.getDeck().poll();
                    player.getHand().add(drawnCard);
                }
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Roller Skates".equalsIgnoreCase(card.getName());
    }
}
