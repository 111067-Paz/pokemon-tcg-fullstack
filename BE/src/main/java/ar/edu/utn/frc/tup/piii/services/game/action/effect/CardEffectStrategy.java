package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;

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
     */
    void execute(GameState state, Long playerId, CardDTO card);

    /**
     * Declares if this strategy supports the execution of a given card.
     *
     * @param card card definition to check
     * @return true if the strategy can execute this card, false otherwise
     */
    boolean supports(CardDTO card);
}
