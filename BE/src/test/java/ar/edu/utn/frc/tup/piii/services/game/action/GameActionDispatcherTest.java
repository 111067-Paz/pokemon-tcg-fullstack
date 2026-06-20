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
import ar.edu.utn.frc.tup.piii.services.game.TurnFlags;
import ar.edu.utn.frc.tup.piii.services.game.action.Retreat;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import java.util.ArrayList;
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
    void dispatch_Retreat_WithActivePokemon() {
        GameState state = new GameState();
        Long playerId = 1L;
        state.setActivePlayerId(playerId);
        
        PlayerState player = new PlayerState();
        player.setUserId(playerId);
        player.setHand(new ArrayList<>());
        player.setBench(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        
        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(0).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setAttachedEnergies(new ArrayList<>());
        activePip.setConditions(new java.util.HashSet<>());
        player.setActivePokemon(activePip);

        UUID replacementId = UUID.randomUUID();
        CardDTO replacementDef = CardDTO.builder().name("Bulbasaur").build();
        PokemonInPlay replacementPip = new PokemonInPlay();
        replacementPip.setInPlayId(replacementId);
        replacementPip.setBaseCard(new CardInstance(UUID.randomUUID(), replacementDef));
        player.getBench().add(replacementPip);

        state.setPlayer1State(player);
        state.setTurnFlags(new TurnFlags());

        Retreat retreatAction = new Retreat((long) replacementId.hashCode());
        
        List<GameEvent> events = gameActionDispatcher.dispatch(state, playerId, retreatAction);
        
        assertNotNull(player.getActivePokemon());
        assertEquals("Bulbasaur", player.getActivePokemon().getBaseCard().getCardDefinition().getName());
        assertTrue(state.getTurnFlags().isHasRetreated());
    }

    @Test
    void dispatch_Retreat_ActivePokemonNull_PromoteOnly() {
        GameState state = new GameState();
        Long playerId = 1L;
        state.setActivePlayerId(playerId);
        
        PlayerState player = new PlayerState();
        player.setUserId(playerId);
        player.setHand(new ArrayList<>());
        player.setBench(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        player.setActivePokemon(null);

        UUID replacementId = UUID.randomUUID();
        CardDTO replacementDef = CardDTO.builder().name("Bulbasaur").build();
        PokemonInPlay replacementPip = new PokemonInPlay();
        replacementPip.setInPlayId(replacementId);
        replacementPip.setBaseCard(new CardInstance(UUID.randomUUID(), replacementDef));
        player.getBench().add(replacementPip);

        state.setPlayer1State(player);
        state.setTurnFlags(new TurnFlags());

        Retreat retreatAction = new Retreat((long) replacementId.hashCode());
        
        List<GameEvent> events = gameActionDispatcher.dispatch(state, playerId, retreatAction);
        
        assertNotNull(player.getActivePokemon());
        assertEquals("Bulbasaur", player.getActivePokemon().getBaseCard().getCardDefinition().getName());
        assertFalse(state.getTurnFlags().isHasRetreated());
        assertTrue(player.getBench().isEmpty());
    }

    @Test
    void dispatch_PlayItem_WithTargetInDiscardPile() {
        GameState state = new GameState();
        Long playerId = 1L;
        PlayerState player = new PlayerState();
        player.setUserId(playerId);
        player.setHand(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        
        UUID itemInstanceId = UUID.randomUUID();
        CardDTO itemDef = CardDTO.builder().name("Max Revive").build();
        CardInstance itemInstance = new CardInstance(itemInstanceId, itemDef);
        player.getHand().add(itemInstance);
        
        UUID targetInstanceId = UUID.randomUUID();
        CardDTO targetDef = CardDTO.builder().name("Pikachu").build();
        CardInstance targetInstance = new CardInstance(targetInstanceId, targetDef);
        player.getDiscardPile().add(targetInstance);
        
        state.setPlayer1State(player);
        
        PlayItem playAction = new PlayItem(itemInstanceId.toString(), (long) targetInstanceId.hashCode());
        
        when(cardEffectStrategyResolver.resolve(itemDef)).thenReturn(cardEffectStrategy);
        
        gameActionDispatcher.dispatch(state, playerId, playAction);
        
        verify(cardEffectStrategyResolver).resolve(itemDef);
        verify(cardEffectStrategy).execute(state, playerId, itemDef, targetInstanceId);
        
        assertFalse(player.getHand().contains(itemInstance));
        assertTrue(player.getDiscardPile().contains(itemInstance));
    }

    @Test
    void dispatch_PlayItem_WithTargetInPlay() {
        GameState state = new GameState();
        Long playerId = 1L;
        PlayerState player = new PlayerState();
        player.setUserId(playerId);
        player.setHand(new ArrayList<>());
        player.setBench(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());
        
        UUID itemInstanceId = UUID.randomUUID();
        CardDTO itemDef = CardDTO.builder().name("Potion").build();
        CardInstance itemInstance = new CardInstance(itemInstanceId, itemDef);
        player.getHand().add(itemInstance);
        
        UUID targetInPlayId = UUID.randomUUID();
        CardDTO targetDef = CardDTO.builder().name("Charmander").build();
        PokemonInPlay targetPokemon = new PokemonInPlay();
        targetPokemon.setInPlayId(targetInPlayId);
        targetPokemon.setBaseCard(new CardInstance(UUID.randomUUID(), targetDef));
        player.getBench().add(targetPokemon);
        
        state.setPlayer1State(player);
        
        PlayItem playAction = new PlayItem(itemInstanceId.toString(), (long) targetInPlayId.hashCode());
        
        when(cardEffectStrategyResolver.resolve(itemDef)).thenReturn(cardEffectStrategy);
        
        gameActionDispatcher.dispatch(state, playerId, playAction);
        
        verify(cardEffectStrategyResolver).resolve(itemDef);
        verify(cardEffectStrategy).execute(state, playerId, itemDef, targetInPlayId);
    }

    @Test
    void dispatch_EvolvePokemon() {
        GameState state = new GameState();
        state.setTurnNumber(1);
        Long playerId = 1L;
        PlayerState player = new PlayerState();
        player.setUserId(playerId);
        player.setHand(new ArrayList<>());
        player.setBench(new ArrayList<>());

        UUID targetInPlayId = UUID.randomUUID();
        CardDTO basicDef = CardDTO.builder().name("Pikachu").hp(60).build();
        PokemonInPlay targetPokemon = new PokemonInPlay();
        targetPokemon.setInPlayId(targetInPlayId);
        targetPokemon.setBaseCard(new CardInstance(UUID.randomUUID(), basicDef));
        targetPokemon.setTurnEnteredPlay(0);
        targetPokemon.setDamageCounters(2); // 20 damage
        player.getBench().add(targetPokemon);

        UUID evolveCardId = UUID.randomUUID();
        CardDTO stage1Def = CardDTO.builder().name("Raichu").hp(90).build();
        CardInstance evolveCardInstance = new CardInstance(evolveCardId, stage1Def);
        player.getHand().add(evolveCardInstance);

        state.setPlayer1State(player);

        EvolvePokemon evolveAction = new EvolvePokemon(evolveCardId.toString(), (long) targetInPlayId.hashCode());

        gameActionDispatcher.dispatch(state, playerId, evolveAction);

        assertFalse(player.getHand().contains(evolveCardInstance));
        assertEquals("Raichu", targetPokemon.getBaseCard().getCardDefinition().getName());
        assertEquals("Pikachu", targetPokemon.getPreEvolutions().get(0).getCardDefinition().getName());
        assertEquals(70, targetPokemon.getCurrentHp());
        assertEquals(1, targetPokemon.getTurnEnteredPlay());
    }
}
