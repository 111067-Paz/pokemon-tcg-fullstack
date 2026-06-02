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

//    @BeforeEach
//    void setUp() {
//        energyValidationHandler = new EnergyValidationHandler();
//        nextHandler = mock(AttackHandler.class);
//        energyValidationHandler.setNextHandler(nextHandler);
//
//        PlayerState p1 = new PlayerState(1L, 6);
//        PlayerState p2 = new PlayerState(2L, 6);
//        GameState gameState = new GameState(1L, p1, p2);
//        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
//    }

    @Test
    void process_shouldCallNextHandler() {
        energyValidationHandler.process(attackContext);

        verify(nextHandler, times(1)).process(attackContext);
    }
}

