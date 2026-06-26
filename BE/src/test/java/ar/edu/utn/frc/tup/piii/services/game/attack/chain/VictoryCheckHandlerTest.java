package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import org.junit.jupiter.api.BeforeEach;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VictoryCheckHandlerTest {

    @Mock
    private VictoryConditionChecker victoryConditionChecker;

    @Mock
    private AttackHandler nextHandler;

    @InjectMocks
    private VictoryCheckHandler victoryCheckHandler;

    private AttackContext attackContext;

    @BeforeEach
    void setUp() {
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        p1.setActivePokemon(PokemonInPlayTestHelper.make(60, false, "Charmander", "Fire"));

        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        p2.setActivePokemon(PokemonInPlayTestHelper.make(60, false, "Bulbasaur", "Grass"));

        GameState gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);
        gameState.setStatus(GameStatus.ACTIVE);

        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);

        victoryCheckHandler.setNextHandler(nextHandler);
    }

    @Test
    void process_shouldCallNextHandlerIfNoVictory() {
        when(victoryConditionChecker.check(attackContext.getGameState())).thenReturn(Optional.empty());

        victoryCheckHandler.process(attackContext);

        verify(nextHandler, times(1)).process(attackContext);
        assertEquals(GameStatus.ACTIVE, attackContext.getGameState().getStatus());
    }

    @Test
    void process_shouldEndGameAndTurnIfVictoryDetected() {
        VictoryResult result = new VictoryResult(1L, VictoryType.PRIZES);
        when(victoryConditionChecker.check(attackContext.getGameState())).thenReturn(Optional.of(result));

        victoryCheckHandler.process(attackContext);

        assertEquals(GameStatus.FINISHED, attackContext.getGameState().getStatus());
        assertTrue(attackContext.isTurnEnded());
        verify(nextHandler, never()).process(attackContext);
    }
}

