package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle Muscle Band card (no-op during action dispatch, resolved passively in damage calculator).
 */
@Component
public class MuscleBandStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        // No-op: Attach Tool logic is handled by the GameActionDispatcher
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Muscle Band".equalsIgnoreCase(card.getName());
    }
}
