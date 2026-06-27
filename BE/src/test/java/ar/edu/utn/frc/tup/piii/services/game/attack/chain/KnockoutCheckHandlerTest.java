package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import org.junit.jupiter.api.BeforeEach;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class KnockoutCheckHandlerTest {

    @Mock
    private KnockoutService knockoutService;

    @Mock
    private AttackHandler nextHandler;

    @InjectMocks
    private KnockoutCheckHandler knockoutCheckHandler;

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

        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);

        knockoutCheckHandler.setNextHandler(nextHandler);
    }

    @Test
    void process_shouldCallKnockoutServiceAndNextHandler() {
        knockoutCheckHandler.process(attackContext);

        verify(knockoutService, times(1)).checkAndProcessKnockouts(attackContext.getGameState());
        verify(nextHandler, times(1)).process(attackContext);
    }
}

