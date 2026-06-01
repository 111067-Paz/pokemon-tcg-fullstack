package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;

import java.util.UUID;

/**
 * Strategy interface to encapsulate dynamic card effects (Trainers and Abilities).
 */
public interface CardEffectStrategy {

    /**
     * Executes the card effect modifying the game state.
     *
     * @param state    current game state
     * @param playerId active player invoking the action
     * @param card     card definition carrying the effect
     * @param targetId optional UUID of the selected target Pokemon (may be null)
     */
    void execute(GameState state, Long playerId, CardDTO card, UUID targetId);

    /**
     * Declares if this strategy supports the execution of a given card.
     *
     * @param card card definition to check
     * @return true if the strategy can execute this card, false otherwise
     */
    boolean supports(CardDTO card);
}
