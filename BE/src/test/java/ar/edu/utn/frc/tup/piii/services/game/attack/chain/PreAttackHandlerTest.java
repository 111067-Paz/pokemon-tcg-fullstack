package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class PreAttackHandlerTest {

    private PreAttackHandler preAttackHandler;
    private AttackContext attackContext;
    private AttackHandler nextHandler;

    @BeforeEach
    void setUp() {
        preAttackHandler = new PreAttackHandler(mock(ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper.class));
        nextHandler = mock(AttackHandler.class);
        preAttackHandler.setNextHandler(nextHandler);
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
    void process_shouldCallNextHandler() {
        preAttackHandler.process(attackContext);
        verify(nextHandler, times(1)).process(attackContext);
    }

    @Test
    void process_shouldNotCallNextHandler_whenTurnIsEnded() {
        attackContext.setTurnEnded(true);
        preAttackHandler.process(attackContext);
        verify(nextHandler, never()).process(attackContext);
    }
}

