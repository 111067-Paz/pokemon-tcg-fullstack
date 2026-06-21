package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TurnManager {

    private final StatusEffectManager statusEffectManager;
    private final KnockoutService knockoutService;
    private final VictoryConditionChecker victoryConditionChecker;

    /**
     * Returns the concrete TurnPhaseState implementation for the current phase in GameState.
     */
    public TurnPhaseState currentPhaseState(GameState state) {
        if (state.getTurnPhase() == null) {
            return new DrawPhaseState();
        }
        return switch (state.getTurnPhase()) {
            case DRAW -> new DrawPhaseState();
            case MAIN -> new MainPhaseState();
            case ATTACK -> new AttackPhaseState();
            case BETWEEN_TURNS -> new BetweenTurnsPhaseState();
        };
    }

    /**
     * Starts a turn. If it is the first turn of the game, skips the draw phase and moves directly to MAIN.
     */
    public void startTurn(GameState state) {
        state.setTurnPhase(TurnPhase.DRAW);
        if (state.isFirstTurnOfGame()) {
            // First turn of the starting player: skip draw and block attack.
            state.setTurnPhase(TurnPhase.MAIN);
        }
    }

    /**
     * Transitions the game state to the next phase.
     */
    public void advancePhase(GameState state, TurnPhase next) {
        state.setTurnPhase(next);
    }

    /**
     * Ends the active player's turn, switches the active player, increments turn number,
     * resets turn flags, clears the first turn of the game flag, and moves to BETWEEN_TURNS phase.
     */
    public void endTurn(GameState state) {
        state.setTurnPhase(TurnPhase.BETWEEN_TURNS);

        // 1. Process status effects
        state.getActivePokemonsInPlay().forEach(statusEffectManager::processBetweenTurns);

        // 2. Process Knockouts
        knockoutService.checkAndProcessKnockouts(state);

        // 3. Check victory conditions
        victoryConditionChecker.check(state).ifPresentOrElse(
                victory -> state.setStatus(GameStatus.FINISHED),
                () -> {
                    // Switch active player
                    Long activePlayerId = state.getActivePlayerId();
                    Long player1Id = state.getPlayer1State().getUserId();
                    Long player2Id = state.getPlayer2State().getUserId();

                    if (player1Id.equals(activePlayerId)) {
                        state.setActivePlayerId(player2Id);
                    } else {
                        state.setActivePlayerId(player1Id);
                    }

                    // Increment turn number
                    state.setTurnNumber(state.getTurnNumber() + 1);

                    // Reset turn flags
                    if (state.getTurnFlags() != null) {
                        state.getTurnFlags().reset();
                    }

                    // The first turn of the game is now over
                    state.setFirstTurnOfGame(false);

                    // Transition to DRAW
                    state.setTurnPhase(TurnPhase.DRAW);

                    // Check if new active player has deck out on start of their turn
                    victoryConditionChecker.check(state).ifPresent(victory -> {
                        state.setStatus(GameStatus.FINISHED);
                    });
                }
        );
    }
}
