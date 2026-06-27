package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.action.DrawCard;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.action.GameActionDispatcher;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameEngineTest {

    @Mock
    private RuleValidator ruleValidator;

    @Mock
    private GameActionDispatcher gameActionDispatcher;

    @Mock
    private VictoryConditionChecker victoryConditionChecker;

    private GameEngine gameEngine;
    private GameState state;
    private final Long playerId = 1L;
    private final GameAction action = new DrawCard();

    @BeforeEach
    void setUp() {
        gameEngine = new GameEngine(ruleValidator, gameActionDispatcher, victoryConditionChecker);
        state = new GameState();
    }

    private void stubValidActionDispatch() {
        when(ruleValidator.validateAction(state, playerId, action)).thenReturn(ValidationResult.ok());
        when(gameActionDispatcher.dispatch(state, playerId, action)).thenReturn(new ArrayList<>());
    }

    @Test
    void processAction_DuringSetupPlacement_NeverChecksVictory() {
        stubValidActionDispatch();
        state.setStatus(GameStatus.SETUP_PLACEMENT);

        gameEngine.processAction(state, playerId, action);

        verify(victoryConditionChecker, never()).check(any());
        assertEquals(GameStatus.SETUP_PLACEMENT, state.getStatus());
    }

    @Test
    void processAction_DuringMulliganPending_NeverChecksVictory() {
        stubValidActionDispatch();
        state.setStatus(GameStatus.MULLIGAN_PENDING);

        gameEngine.processAction(state, playerId, action);

        verify(victoryConditionChecker, never()).check(any());
    }

    @Test
    void processAction_WhenActive_ChecksVictoryAndFinishesOnWin() {
        stubValidActionDispatch();
        state.setStatus(GameStatus.ACTIVE);
        VictoryResult victory = new VictoryResult(playerId, VictoryType.PRIZES);
        when(victoryConditionChecker.check(state)).thenReturn(Optional.of(victory));

        GameResult result = gameEngine.processAction(state, playerId, action);

        verify(victoryConditionChecker).check(state);
        assertEquals(GameStatus.FINISHED, result.getUpdatedState().getStatus());
        assertEquals(playerId, result.getUpdatedState().getWinnerId());
        assertEquals(VictoryType.PRIZES, result.getUpdatedState().getVictoryType());
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("GAME_END")));
    }

    @Test
    void processAction_WhenActiveAndNoVictory_StaysActive() {
        stubValidActionDispatch();
        state.setStatus(GameStatus.ACTIVE);
        when(victoryConditionChecker.check(state)).thenReturn(Optional.empty());

        GameResult result = gameEngine.processAction(state, playerId, action);

        assertEquals(GameStatus.ACTIVE, result.getUpdatedState().getStatus());
        assertTrue(result.getEvents().stream().noneMatch(e -> e.getType().equals("GAME_END")));
    }

    @Test
    void processAction_InvalidAction_NeverDispatchesOrChecksVictory() {
        state.setStatus(GameStatus.ACTIVE);
        when(ruleValidator.validateAction(state, playerId, action))
                .thenReturn(ValidationResult.fail(ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation.WRONG_PHASE, "nope"));

        GameResult result = gameEngine.processAction(state, playerId, action);

        verify(gameActionDispatcher, never()).dispatch(any(), any(), any());
        verify(victoryConditionChecker, never()).check(any());
        assertEquals(1, result.getEvents().size());
        assertEquals("INVALID_ACTION", result.getEvents().get(0).getType());
    }

    @Test
    void processAction_SuddenDeath_FinishesGameWithNoWinner() {
        stubValidActionDispatch();
        state.setStatus(GameStatus.ACTIVE);
        VictoryResult suddenDeathResult = new VictoryResult(null, VictoryType.SUDDEN_DEATH);
        when(victoryConditionChecker.check(state)).thenReturn(Optional.of(suddenDeathResult));

        GameResult result = gameEngine.processAction(state, playerId, action);

        assertEquals(GameStatus.FINISHED, result.getUpdatedState().getStatus());
        assertNull(result.getUpdatedState().getWinnerId());
        assertEquals(VictoryType.SUDDEN_DEATH, result.getUpdatedState().getVictoryType());
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("GAME_END")));
    }
}
