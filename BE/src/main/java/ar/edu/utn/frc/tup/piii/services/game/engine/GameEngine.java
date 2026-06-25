package ar.edu.utn.frc.tup.piii.services.game.engine;


import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.action.GameActionDispatcher;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GameEngine {

    private final RuleValidator ruleValidator;
    private final GameActionDispatcher gameActionDispatcher;
    private final VictoryConditionChecker victoryConditionChecker;

    /**
     * Functional rules engine core. Validates, executes actions, and checks for game-ending conditions.
     * Pure and completely decoupled from databases, WebSockets, or outside IO.
     */
    public GameResult processAction(GameState currentState, Long playerId, GameAction action) {
        // 1. Validate rules
        ValidationResult validation = ruleValidator.validateAction(currentState, playerId, action);
        if (!validation.valid()) {
            // Return failure containing validation error codes
            List<GameEvent> errorEvents = new ArrayList<>();
            errorEvents.add(new GameEvent("INVALID_ACTION", validation.message(), playerId));
            return new GameResult(currentState, errorEvents);
        }

        // 2. Execute action mutations
        List<GameEvent> events = gameActionDispatcher.dispatch(currentState, playerId, action);

        // 3. Post-execution Victory/End game checks.
        if (currentState.getStatus() == GameStatus.ACTIVE) {
            Optional<VictoryResult> victoryOpt = victoryConditionChecker.check(currentState);
            if (victoryOpt.isPresent()) {
                VictoryResult result = victoryOpt.get();
                currentState.setStatus(GameStatus.FINISHED);
                currentState.setWinnerId(result.getWinnerId());
                currentState.setVictoryType(result.getVictoryType());

                String msg = result.getWinnerId() != null
                        ? "Game ended. Winner ID: " + result.getWinnerId() + " via " + result.getVictoryType()
                        : "Game ended in Sudden Death!";
                events.add(new GameEvent("GAME_FINISHED", msg, result.getWinnerId()));
            }
        }

        return new GameResult(currentState, events);
    }
}
