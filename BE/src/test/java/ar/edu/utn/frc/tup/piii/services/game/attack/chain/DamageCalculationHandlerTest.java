package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DamageCalculationHandlerTest {

    @Mock
    private DamageCalculator damageCalculator;

    @Mock
    private AttackHandler nextHandler;

    @InjectMocks
    private DamageCalculationHandler damageCalculationHandler;

    private AttackContext attackContext;

    @BeforeEach
    void setUp() {
        PlayerState p1 = new PlayerState(1L, 6);
        PlayerState p2 = new PlayerState(2L, 6);
        GameState gameState = new GameState(1L, p1, p2);
        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
        
        damageCalculationHandler.setNextHandler(nextHandler);
    }

    @Test
    void process_shouldCallDamageCalculatorAndNextHandler() {
        damageCalculationHandler.process(attackContext);

        verify(damageCalculator, times(1)).calculate(attackContext);
        verify(nextHandler, times(1)).process(attackContext);
    }
}

