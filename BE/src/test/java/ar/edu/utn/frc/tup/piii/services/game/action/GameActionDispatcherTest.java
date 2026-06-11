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
}
