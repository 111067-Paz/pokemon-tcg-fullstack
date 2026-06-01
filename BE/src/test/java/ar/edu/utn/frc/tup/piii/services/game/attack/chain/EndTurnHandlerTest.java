package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class EndTurnHandlerTest {

    private EndTurnHandler endTurnHandler;
    private AttackContext attackContext;
    private AttackHandler nextHandler;

//    @BeforeEach
//    void setUp() {
//        endTurnHandler = new EndTurnHandler();
//        nextHandler = mock(AttackHandler.class);
//        endTurnHandler.setNextHandler(nextHandler);
//
//        PlayerState p1 = new PlayerState(1L, 6);
//        PlayerState p2 = new PlayerState(2L, 6);
//        GameState gameState = new GameState(1L, p1, p2);
//        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
//    }

    @Test
    void process_shouldSetTurnEndedToTrue() {
        endTurnHandler.process(attackContext);

        assertTrue(attackContext.isTurnEnded());
        // Since turnEnded is true, the base AttackHandler.handleNext(context)
        // should NOT call the next handler's process method based on our base implementation.
        verify(nextHandler, never()).process(attackContext);
    }
}

