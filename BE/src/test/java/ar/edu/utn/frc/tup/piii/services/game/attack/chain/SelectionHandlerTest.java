package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class SelectionHandlerTest {

    private SelectionHandler selectionHandler;
    private AttackContext attackContext;
    private AttackHandler nextHandler;

    @BeforeEach
    void setUp() {
        selectionHandler = new SelectionHandler();
        nextHandler = mock(AttackHandler.class);
        selectionHandler.setNextHandler(nextHandler);
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        p1.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Charmander", "Fire"));

        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        p2.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass"));

        GameState gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);

        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
    }

    @Test
    void process_shouldCallNextHandler() {
        selectionHandler.process(attackContext);
        verify(nextHandler, times(1)).process(attackContext);
    }
}

