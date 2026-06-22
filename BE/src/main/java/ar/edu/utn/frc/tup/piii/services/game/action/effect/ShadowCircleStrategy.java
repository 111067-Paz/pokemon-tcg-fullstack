package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle Shadow Circle card (no-op during action dispatch, resolved passively in damage calculator).
 */
@Component
public class ShadowCircleStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        // No-op: Play Stadium logic is handled by the GameActionDispatcher
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Shadow Circle".equalsIgnoreCase(card.getName());
    }
}
