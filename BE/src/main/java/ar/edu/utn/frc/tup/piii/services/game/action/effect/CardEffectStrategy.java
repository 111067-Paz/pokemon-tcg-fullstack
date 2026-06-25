package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;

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
     * Executes the card effect modifying the game state, specifying both target and source UUIDs.
     *
     * @param state    current game state
     * @param playerId active player invoking the action
     * @param card     card definition carrying the effect
     * @param targetId optional UUID of the selected target Pokemon (may be null)
     * @param sourceId optional UUID of the selected source Pokemon (may be null)
     */
    default void execute(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        execute(state, playerId, card, targetId);
    }

    /**
     * Validates if the card effect can be executed with the given targets.
     *
     * @param state    current game state
     * @param playerId active player invoking the action
     * @param card     card definition carrying the effect
     * @param targetId optional UUID of the selected target Pokemon (may be null)
     * @param sourceId optional UUID of the selected source Pokemon (may be null)
     * @return ValidationResult indicating if validation succeeded
     */
    default ValidationResult validate(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        return ValidationResult.ok();
    }

    /**
     * Declares if this strategy's ability bypasses the global turn limit of 1 ability use per turn.
     *
     * @return true if the turn limit is bypassed, false otherwise
     */
    default boolean isTurnLimitBypassed() {
        return false;
    }

    /**
     * Declares if this strategy supports the execution of a given card.
     *
     * @param card card definition to check
     * @return true if the strategy can execute this card, false otherwise
     */
    boolean supports(CardDTO card);
}
