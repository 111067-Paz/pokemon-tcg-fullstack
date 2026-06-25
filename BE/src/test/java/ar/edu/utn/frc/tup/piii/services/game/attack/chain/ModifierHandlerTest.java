package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class ModifierHandlerTest {

    @Test
    void process_shouldCallNextHandler() {
        ModifierHandler handler = new ModifierHandler(new java.util.ArrayList<>());
        AttackHandler nextHandler = mock(AttackHandler.class);
        handler.setNextHandler(nextHandler);

        AttackContext context = mock(AttackContext.class);
        when(context.isTurnEnded()).thenReturn(false);

        handler.process(context);

        verify(nextHandler, times(1)).process(context);
    }
}
