//package ar.edu.utn.frc.tup.piii.services.game.attack.chain;
//
//import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
//import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
//import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//
//import static org.mockito.Mockito.*;
//
//class ModifierHandlerTest {
//
//    private ModifierHandler modifierHandler;
//    private AttackContext attackContext;
//    private AttackHandler nextHandler;
//
//    @BeforeEach
//    void setUp() {
//        modifierHandler = new ModifierHandler();
//        nextHandler = mock(AttackHandler.class);
//        modifierHandler.setNextHandler(nextHandler);
//
//        PlayerState p1 = new PlayerState(1L, 6);
//        PlayerState p2 = new PlayerState(2L, 6);
//        GameState gameState = new GameState(1L, p1, p2);
//        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
//    }
//
//    @Test
//    void process_shouldCallNextHandler() {
//        modifierHandler.process(attackContext);
//        verify(nextHandler, times(1)).process(attackContext);
//    }
//}
//
