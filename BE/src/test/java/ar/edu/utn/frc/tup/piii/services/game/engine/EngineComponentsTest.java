package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.action.DrawCard;
import ar.edu.utn.frc.tup.piii.services.game.action.GameActionDispatcher;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackChainBuilder;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackResult;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class EngineComponentsTest {

    @Test
    void testCoinFlip() {
        ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService coinFlipService = 
            new ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService();
        
        boolean result1 = coinFlipService.flipCoin();
        // Just checking execution without exception
    }

    @Test
    void testAttackContext() {
        GameState state = new GameState();
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        state.setPlayer1State(p1);
        state.setPlayer2State(p2);

        AttackContext context = new AttackContext(state, 1L, "Tackle", 30);
        assertThat(context.getGameState()).isEqualTo(state);
        assertThat(context.getAttackerPlayer()).isEqualTo(p1);
        assertThat(context.getDefenderPlayer()).isEqualTo(p2);
        assertThat(context.getAttackName()).isEqualTo("Tackle");
        assertThat(context.getBaseDamage()).isEqualTo(30);
        assertThat(context.getEffectText()).isNull();

        AttackContext context2 = new AttackContext(state, 2L, "Ember", 40, "Discard 1 Energy");
        assertThat(context2.getAttackerPlayer()).isEqualTo(p2);
        assertThat(context2.getDefenderPlayer()).isEqualTo(p1);
        assertThat(context2.getAttackName()).isEqualTo("Ember");
        assertThat(context2.getBaseDamage()).isEqualTo(40);
        assertThat(context2.getEffectText()).isEqualTo("Discard 1 Energy");

        // Setters/getters
        context2.setCalculatedDamage(50);
        context2.setAttackFailed(true);
        context2.setTurnEnded(true);
        context2.setTargetPokemonId(999L);
        assertThat(context2.getCalculatedDamage()).isEqualTo(50);
        assertThat(context2.isAttackFailed()).isTrue();
        assertThat(context2.isTurnEnded()).isTrue();
        assertThat(context2.getTargetPokemonId()).isEqualTo(999L);
    }

    @Test
    void testAttackResolver() {
        GameState state = new GameState();
        state.setStatus(GameStatus.ACTIVE);
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        state.setPlayer1State(p1);
        state.setPlayer2State(p2);

        AttackChainBuilder chainBuilder = mock(AttackChainBuilder.class);
        AttackHandler handler = mock(AttackHandler.class);
        when(chainBuilder.buildChain()).thenReturn(handler);

        AttackResolver attackResolver = new AttackResolver(chainBuilder);
        AttackResult result = attackResolver.executeAttack(state, 1L, "Scratch", 10);
        
        assertThat(result.isAttackerWinner()).isFalse();
        assertThat(result.isDefenderWinner()).isFalse();

        // Finish game to cover the victory path
        state.setStatus(GameStatus.FINISHED);
        AttackResult resultFinished = attackResolver.executeAttack(state, 1L, "Scratch", 10);
        assertThat(resultFinished.isAttackerWinner()).isTrue();
    }

    @Test
    void testGameEngine() {
        RuleValidator ruleValidator = mock(RuleValidator.class);
        GameActionDispatcher dispatcher = mock(GameActionDispatcher.class);
        VictoryConditionChecker victoryChecker = mock(VictoryConditionChecker.class);
        GameEngine engine = new GameEngine(ruleValidator, dispatcher, victoryChecker);

        GameState state = new GameState();
        state.setStatus(GameStatus.ACTIVE);
        GameAction action = new DrawCard();

        // 1. Rule validation fails
        when(ruleValidator.validateAction(state, 1L, action))
                .thenReturn(ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult.fail(
                        ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation.WRONG_PHASE, "Invalid phase"));
        
        GameResult resultFail = engine.processAction(state, 1L, action);
        assertThat(resultFail.getEvents()).hasSize(1);
        assertThat(resultFail.getEvents().get(0).getType()).isEqualTo("INVALID_ACTION");

        // 2. Rule validation succeeds, no victory
        when(ruleValidator.validateAction(state, 1L, action))
                .thenReturn(ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult.ok());
        when(dispatcher.dispatch(state, 1L, action)).thenAnswer(invocation ->
                new ArrayList<>(List.of(new GameEvent("SOME_EVENT", "Message", 1L))));
        when(victoryChecker.check(state)).thenReturn(Optional.empty());

        GameResult resultOk = engine.processAction(state, 1L, action);
        assertThat(resultOk.getEvents()).hasSize(1);
        assertThat(resultOk.getEvents().get(0).getType()).isEqualTo("SOME_EVENT");

        // 3. Victory check returns winner
        VictoryResult victoryResult = new VictoryResult(1L, ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES);
        when(victoryChecker.check(state)).thenReturn(Optional.of(victoryResult));

        GameResult resultWinner = engine.processAction(state, 1L, action);
        assertThat(state.getStatus()).isEqualTo(GameStatus.FINISHED);
        assertThat(state.getWinnerId()).isEqualTo(1L);
        assertThat(state.getVictoryType()).isEqualTo(ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES);
        assertThat(resultWinner.getEvents().stream().anyMatch(e -> e.getType().equals("GAME_FINISHED"))).isTrue();

        // 4. Sudden Death victory check (no winner ID)
        state.setStatus(GameStatus.ACTIVE);
        VictoryResult suddenDeathResult = new VictoryResult(null, ar.edu.utn.frc.tup.piii.enums.VictoryType.SUDDEN_DEATH);
        when(victoryChecker.check(state)).thenReturn(Optional.of(suddenDeathResult));
        GameResult resultSudden = engine.processAction(state, 1L, action);
        assertThat(resultSudden.getEvents().stream().anyMatch(e -> e.getType().equals("GAME_FINISHED"))).isTrue();
    }
}
