package ar.edu.utn.frc.tup.piii.services.game.action;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Central dispatcher to execute card effects during gameplay actions.
 */
@Component
@RequiredArgsConstructor
public class GameActionDispatcher {

    private final CardEffectStrategyResolver cardEffectStrategyResolver;

    /**
     * Dispatches the execution of a card effect to the resolved strategy.
     *
     * @param state    current game state
     * @param playerId player who plays the card
     * @param card     card being played
     * @param targetId optional UUID of the selected target Pokemon (may be null)
     */
    public void dispatch(GameState state, Long playerId, CardDTO card, UUID targetId) {
        cardEffectStrategyResolver.resolve(card).execute(state, playerId, card, targetId);
    }
}
