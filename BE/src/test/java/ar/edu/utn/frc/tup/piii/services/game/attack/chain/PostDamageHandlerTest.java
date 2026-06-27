package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.passive.PostDamagePassiveStrategy;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostDamageHandlerTest {

    @Mock
    private StatusEffectManager statusEffectManager;

    @Mock
    private AttackHandler nextHandler;

    @Mock
    private PostDamagePassiveStrategy dummyStrategy;

    private PostDamageHandler postDamageHandler;
    private AttackContext attackContext;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;

    @BeforeEach
    void setUp() {
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        attacker = PokemonInPlayTestHelper.make(60, false, "Charmander", "Fire");
        p1.setActivePokemon(attacker);

        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        defender = PokemonInPlayTestHelper.make(60, false, "Bulbasaur", "Grass");
        p2.setActivePokemon(defender);

        GameState gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);

        attackContext = new AttackContext(gameState, 1L, "Tackle", 10);
        attackContext.setCalculatedDamage(30);
        
        List<PostDamagePassiveStrategy> strategies = new ArrayList<>();
        strategies.add(dummyStrategy);

        postDamageHandler = new PostDamageHandler(statusEffectManager, strategies, new ArrayList<>());
        postDamageHandler.setNextHandler(nextHandler);
    }

    @Test
    void process_shouldApplyAttackEffectAndInvokeStrategies() {
        AbilityDTO dummyAbility = AbilityDTO.builder()
                .id(1L)
                .name("Dummy Ability")
                .abilityType("Ability")
                .effectText("Effect")
                .build();
        defender.getBaseCard().getCardDefinition().setAbilities(List.of(dummyAbility));

        when(dummyStrategy.supports("Dummy Ability")).thenReturn(true);

        postDamageHandler.process(attackContext);

        verify(statusEffectManager, times(1)).applyAttackEffect(attackContext);
        verify(dummyStrategy, times(1)).execute(attackContext, defender);
        verify(nextHandler, times(1)).process(attackContext);
    }
}
