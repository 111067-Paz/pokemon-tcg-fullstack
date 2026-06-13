package ar.edu.utn.frc.tup.piii.services.game.action;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategy;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class GameActionDispatcherTest {

    @Mock
    private CardEffectStrategyResolver cardEffectStrategyResolver;

    @Mock
    private CardEffectStrategy cardEffectStrategy;

    @InjectMocks
    private GameActionDispatcher gameActionDispatcher;

    @Test
    void dispatch_shouldResolveAndExecuteStrategy() {
        GameState state = new GameState();
        CardDTO card = CardDTO.builder().name("Potion").build();
        Long playerId = 1L;
        UUID targetId = UUID.randomUUID();

        when(cardEffectStrategyResolver.resolve(card)).thenReturn(cardEffectStrategy);

        gameActionDispatcher.dispatch(state, playerId, card, targetId);

        verify(cardEffectStrategyResolver).resolve(card);
        verify(cardEffectStrategy).execute(state, playerId, card, targetId);
    }

    @Test
    void dispatch_EvolvePokemon() {
        GameState state = new GameState();
        state.setTurnNumber(1);

        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        state.setPlayer1State(p1);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .hp(90)
                .evolvesFrom("Pikachu")
                .build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        p1.getHand().add(cardInstance);

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setConditions(new java.util.HashSet<>(List.of(ar.edu.utn.frc.tup.piii.enums.SpecialCondition.POISONED)));
        activePip.setDamageCounters(2);
        activePip.setCurrentHp(40);
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        p1.setActivePokemon(activePip);

        EvolvePokemon evolveAction = new EvolvePokemon(cardId.toString(), (long) activePip.getInPlayId().hashCode());

        var events = gameActionDispatcher.dispatch(state, 1L, evolveAction);

        // Verify card was removed from hand
        assertTrue(p1.getHand().isEmpty());

        // Verify base card evolved
        assertEquals("Raichu", activePip.getBaseCard().getCardDefinition().getName());

        // Verify conditions cleared
        assertTrue(activePip.getConditions().isEmpty());

        // Verify HP updated (90 - 20 = 70)
        assertEquals(70, activePip.getCurrentHp());

        // Verify events recorded
        assertEquals(1, events.size());
        assertEquals("EVOLVE_POKEMON", events.get(0).getType());
    }
}
