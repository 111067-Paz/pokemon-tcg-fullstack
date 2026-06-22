package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
2:  * Strategy to handle Hard Charm card (no-op during action dispatch, resolved passively in damage calculator).
3:  */
@Component
public class HardCharmStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        // No-op: Attach Tool logic is handled by the GameActionDispatcher
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Hard Charm".equalsIgnoreCase(card.getName());
    }
}
