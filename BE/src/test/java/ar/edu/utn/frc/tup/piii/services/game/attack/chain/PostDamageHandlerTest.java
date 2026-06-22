package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostDamageHandlerTest {

    @Mock
    private StatusEffectManager statusEffectManager;

    @Mock
    private AttackHandler nextHandler;

    @InjectMocks
    private PostDamageHandler postDamageHandler;

    private AttackContext attackContext;

    @BeforeEach
    void setUp() {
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

        postDamageHandler.setNextHandler(nextHandler);
    }

    @Test
    void process_shouldApplyAttackEffectThenCallNextHandler() {
        postDamageHandler.process(attackContext);

        verify(statusEffectManager, times(1)).applyAttackEffect(attackContext);
        verify(nextHandler, times(1)).process(attackContext);
    }
}

