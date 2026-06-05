package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class EnergyValidationHandlerTest {

    private EnergyValidationHandler energyValidationHandler;
    private AttackContext attackContext;
    private AttackHandler nextHandler;

    @BeforeEach
    void setUp() {
        energyValidationHandler = new EnergyValidationHandler();
        nextHandler = mock(AttackHandler.class);
        energyValidationHandler.setNextHandler(nextHandler);

        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        GameState gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);
        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
    }

    @Test
    void process_shouldCallNextHandler() {
        energyValidationHandler.process(attackContext);

        verify(nextHandler, times(1)).process(attackContext);
    }
}

