package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import java.util.UUID;

import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class EndTurnHandlerTest {

    private EndTurnHandler endTurnHandler;
    private AttackContext attackContext;
    private AttackHandler nextHandler;
    @Mock
    private TurnManager turnManager;

    @BeforeEach
    void setUp() {
        endTurnHandler = new EndTurnHandler(turnManager);
        nextHandler = mock(AttackHandler.class);
        endTurnHandler.setNextHandler(nextHandler);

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

        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
    }

    @Test
    void process_shouldSetTurnEndedToTrue() {
        endTurnHandler.process(attackContext);

        assertTrue(attackContext.isTurnEnded());
        // Since turnEnded is true, the base AttackHandler.handleNext(context)
        // should NOT call the next handler's process method based on our base implementation.
        verify(nextHandler, never()).process(attackContext);
    }
}

