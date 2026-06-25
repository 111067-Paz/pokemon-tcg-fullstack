package ar.edu.utn.frc.tup.piii.services.game.action;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategy;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackChainBuilder;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.services.game.setup.GameSetupService;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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

    @Mock
    private TurnManager turnManager;

    @Mock
    private AttackChainBuilder attackChainBuilder;

    @Mock
    private GameSetupService gameSetupService;

    @Mock
    private MulliganService mulliganService;

    @InjectMocks
    private GameActionDispatcher gameActionDispatcher;

    private GameState state;
    private PlayerState player1;
    private PlayerState player2;
    private final Long p1Id = 1L;
    private final Long p2Id = 2L;

    @BeforeEach
    void setUp() {
        state = new GameState();
        player1 = new PlayerState();
        player1.setUserId(p1Id);
        player2 = new PlayerState();
        player2.setUserId(p2Id);
        state.setPlayer1State(player1);
        state.setPlayer2State(player2);
    }

    @Test
    void dispatch_shouldResolveAndExecuteStrategyLegacy() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        UUID targetId = UUID.randomUUID();

        when(cardEffectStrategyResolver.resolve(card)).thenReturn(cardEffectStrategy);

        gameActionDispatcher.dispatch(state, p1Id, card, targetId);

        verify(cardEffectStrategyResolver).resolve(card);
        verify(cardEffectStrategy).execute(state, p1Id, card, targetId);
    }

    @Test
    void dispatch_DrawCard_inDrawPhase() {
        state.setTurnPhase(TurnPhase.DRAW);
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Energy").build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getDeck().add(cardInstance);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new DrawCard());

        assertTrue(player1.getHand().contains(cardInstance));
        assertTrue(player1.getDeck().isEmpty());
        assertTrue(state.getTurnFlags().isHasDrawn());
        verify(turnManager).advancePhase(state, TurnPhase.MAIN);
        assertEquals(2, events.size());
        assertEquals("DRAW_CARD", events.get(0).getType());
        assertEquals("PHASE_CHANGED", events.get(1).getType());
    }

    @Test
    void dispatch_DrawCard_inMainPhase() {
        state.setTurnPhase(TurnPhase.MAIN);
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Energy").build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getDeck().add(cardInstance);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new DrawCard());

        assertTrue(player1.getHand().contains(cardInstance));
        verify(turnManager, never()).advancePhase(any(), any());
        assertEquals(1, events.size());
        assertEquals("DRAW_CARD", events.get(0).getType());
    }

    @Test
    void dispatch_PlayBasicPokemon() {
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Squirtle").hp(60).build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new PlayBasicPokemon(cardId.toString()));

        assertTrue(player1.getHand().isEmpty());
        assertEquals(1, player1.getBench().size());
        PokemonInPlay pip = player1.getBench().get(0);
        assertEquals(cardInstance, pip.getBaseCard());
        assertEquals(60, pip.getCurrentHp());
        assertEquals(0, pip.getDamageCounters());
        assertFalse(pip.isActive());
        assertEquals(1, events.size());
        assertEquals("PLAY_BASIC_POKEMON", events.get(0).getType());
    }

    @Test
    void dispatch_EvolvePokemon() {
        state.setTurnNumber(3);
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .hp(90)
                .evolvesFrom("Pikachu")
                .build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.POISONED)));
        activePip.setDamageCounters(2);
        activePip.setCurrentHp(40);
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        player1.setActivePokemon(activePip);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new EvolvePokemon(cardId.toString(), (long) activePip.getInPlayId().hashCode()));

        assertTrue(player1.getHand().isEmpty());
        assertEquals("Raichu", activePip.getBaseCard().getCardDefinition().getName());
        assertTrue(activePip.getConditions().isEmpty());
        assertEquals(70, activePip.getCurrentHp());
        assertEquals(3, activePip.getTurnEnteredPlay());
        assertEquals(1, events.size());
        assertEquals("EVOLVE_POKEMON", events.get(0).getType());
    }

    @Test
    void dispatch_AttachEnergy() {
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Lightning Energy").supertype(CardSupertype.ENERGY).build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        player1.setActivePokemon(activePip);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new AttachEnergy(cardId.toString(), (long) activePip.getInPlayId().hashCode()));

        assertTrue(player1.getHand().isEmpty());
        assertTrue(activePip.getAttachedEnergies().contains(cardInstance));
        assertTrue(state.getTurnFlags().isHasAttachedEnergy());
        assertEquals(1, events.size());
        assertEquals("ATTACH_ENERGY", events.get(0).getType());
    }

    @Test
    void dispatch_AttachEnergy_RainbowEnergy_AppliesDamage() {
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Rainbow Energy").supertype(CardSupertype.ENERGY).build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setCurrentHp(60);
        activePip.setDamageCounters(0);
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        player1.setActivePokemon(activePip);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new AttachEnergy(cardId.toString(), (long) activePip.getInPlayId().hashCode()));

        assertTrue(player1.getHand().isEmpty());
        assertTrue(activePip.getAttachedEnergies().contains(cardInstance));
        assertTrue(state.getTurnFlags().isHasAttachedEnergy());
        
        // Rainbow Energy should apply 10 damage (1 counter) when attached
        assertEquals(1, activePip.getDamageCounters());
        assertEquals(50, activePip.getCurrentHp());

        // Events should contain DAMAGE_APPLIED and ATTACH_ENERGY
        assertEquals(2, events.size());
        assertEquals("DAMAGE_APPLIED", events.get(0).getType());
        assertEquals("ATTACH_ENERGY", events.get(1).getType());
    }

    @Test
    void dispatch_Retreat_DoubleColorlessEnergy_DiscardsCorrectly() {
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.BURNED)));
        activePip.setActive(true);
        activePip.setAttachedEnergies(new ArrayList<>());
        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(2).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        player1.setActivePokemon(activePip);

        CardInstance dce = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Double Colorless Energy").build());
        activePip.getAttachedEnergies().add(dce);

        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(UUID.randomUUID());
        benchPip.setActive(false);
        benchPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bulbasaur").build()));
        player1.getBench().add(benchPip);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new Retreat((long) benchPip.getInPlayId().hashCode()));

        assertTrue(activePip.getConditions().isEmpty());
        assertFalse(activePip.isActive());
        assertTrue(activePip.getAttachedEnergies().isEmpty()); // The DCE (which satisfies 2 cost) is discarded
        assertTrue(player1.getDiscardPile().contains(dce));
        assertTrue(player1.getBench().contains(activePip));
        assertFalse(player1.getBench().contains(benchPip));
        assertEquals(benchPip, player1.getActivePokemon());
        assertTrue(benchPip.isActive());
        assertTrue(state.getTurnFlags().isHasRetreated());
        assertEquals(1, events.size());
        assertEquals("RETREAT_POKEMON", events.get(0).getType());
    }

    @Test
    void dispatch_Retreat() {
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.BURNED)));
        activePip.setActive(true);
        activePip.setAttachedEnergies(new ArrayList<>());
        CardDTO activeDef = CardDTO.builder().name("Squirtle").retreatCost(1).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        player1.setActivePokemon(activePip);

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Water Energy").build());
        activePip.getAttachedEnergies().add(energy);

        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(UUID.randomUUID());
        benchPip.setActive(false);
        benchPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bulbasaur").build()));
        player1.getBench().add(benchPip);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new Retreat((long) benchPip.getInPlayId().hashCode()));

        assertTrue(activePip.getConditions().isEmpty());
        assertFalse(activePip.isActive());
        assertTrue(activePip.getAttachedEnergies().isEmpty());
        assertTrue(player1.getDiscardPile().contains(energy));
        assertTrue(player1.getBench().contains(activePip));
        assertFalse(player1.getBench().contains(benchPip));
        assertEquals(benchPip, player1.getActivePokemon());
        assertTrue(benchPip.isActive());
        assertTrue(state.getTurnFlags().isHasRetreated());
        assertEquals(1, events.size());
        assertEquals("RETREAT_POKEMON", events.get(0).getType());
    }

    @Test
    void dispatch_PlayItem() {
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Super Potion").supertype(CardSupertype.TRAINER).build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        player1.setActivePokemon(activePip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(cardEffectStrategy);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new PlayItem(cardId.toString(), (long) activePip.getInPlayId().hashCode()));

        assertTrue(player1.getHand().isEmpty());
        assertTrue(player1.getDiscardPile().contains(cardInstance));
        verify(cardEffectStrategy).execute(state, p1Id, cardDef, activePip.getInPlayId());
        assertEquals(1, events.size());
        assertEquals("PLAY_ITEM", events.get(0).getType());
    }

    @Test
    void dispatch_PlaySupporter() {
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Professor Sycamore").supertype(CardSupertype.TRAINER).build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(cardEffectStrategy);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new PlaySupporter(cardId.toString()));

        assertTrue(player1.getHand().isEmpty());
        assertTrue(player1.getDiscardPile().contains(cardInstance));
        assertTrue(state.getTurnFlags().isHasPlayedSupporter());
        verify(cardEffectStrategy).execute(state, p1Id, cardDef, null);
        assertEquals(1, events.size());
        assertEquals("PLAY_SUPPORTER", events.get(0).getType());
    }

    @Test
    void dispatch_PlayStadium() {
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Viridian Forest").supertype(CardSupertype.TRAINER).build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new PlayStadium(cardId.toString()));

        assertTrue(player1.getHand().isEmpty());
        assertEquals(cardInstance, state.getStadiumCard());
        assertTrue(state.getTurnFlags().isHasPlayedStadium());
        assertEquals(1, events.size());
        assertEquals("PLAY_STADIUM", events.get(0).getType());
    }

    @Test
    void dispatch_AttachTool() {
        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder().name("Muscle Band").supertype(CardSupertype.TRAINER).build();
        CardInstance cardInstance = new CardInstance(cardId, cardDef);
        player1.getHand().add(cardInstance);

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        player1.setActivePokemon(activePip);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new AttachTool(cardId.toString(), (long) activePip.getInPlayId().hashCode()));

        assertTrue(player1.getHand().isEmpty());
        assertEquals(cardInstance, activePip.getAttachedTool());
        assertEquals(1, events.size());
        assertEquals("ATTACH_TOOL", events.get(0).getType());
    }

    @Test
    void dispatch_DeclareAttack() {
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        AttackDTO attack = AttackDTO.builder().name("Thunderbolt").baseDamage(30).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").attacks(List.of(attack)).build()));
        player1.setActivePokemon(activePip);

        AttackHandler attackHandler = mock(AttackHandler.class);
        when(attackChainBuilder.buildChain()).thenReturn(attackHandler);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new DeclareAttack(0));

        verify(attackHandler).process(any());
        verify(turnManager, never()).endTurn(any());
        assertEquals(1, events.size());
        assertEquals("ATTACK_RESOLVED", events.get(0).getType());
    }

    @Test
    void dispatch_DeclareAttack_PassesTargetPokemonIdToContext() {
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        AttackDTO attack = AttackDTO.builder().name("Luring Glow").baseDamage(0).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Volbeat").attacks(List.of(attack)).build()));
        player1.setActivePokemon(activePip);

        AttackHandler attackHandler = mock(AttackHandler.class);
        when(attackChainBuilder.buildChain()).thenReturn(attackHandler);

        gameActionDispatcher.dispatch(state, p1Id, new DeclareAttack(0, 12345L));

        ArgumentCaptor<AttackContext> ctxCaptor = ArgumentCaptor.forClass(AttackContext.class);
        verify(attackHandler).process(ctxCaptor.capture());
        assertEquals(12345L, ctxCaptor.getValue().getTargetPokemonId());
    }

    @Test
    void dispatch_DeclareAttack_WhenAttackFails_EndsTurnAutomatically() {
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        AttackDTO attack = AttackDTO.builder().name("Signal Beam").baseDamage(30).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Volbeat").attacks(List.of(attack)).build()));
        player1.setActivePokemon(activePip);

        AttackHandler attackHandler = mock(AttackHandler.class);
        doAnswer(invocation -> {
            AttackContext ctx = invocation.getArgument(0);
            ctx.setAttackFailed(true);
            return null;
        }).when(attackHandler).process(any());
        when(attackChainBuilder.buildChain()).thenReturn(attackHandler);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new DeclareAttack(0));

        verify(turnManager).endTurn(state);
        assertEquals(1, events.size());
        assertEquals("ATTACK_FAILED", events.get(0).getType());
    }

    @Test
    void dispatch_DeclareAttack_WhenAttackFailsAndGameAlreadyFinished_DoesNotEndTurnAgain() {
        state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.FINISHED);

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        AttackDTO attack = AttackDTO.builder().name("Signal Beam").baseDamage(30).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Volbeat").attacks(List.of(attack)).build()));
        player1.setActivePokemon(activePip);

        AttackHandler attackHandler = mock(AttackHandler.class);
        doAnswer(invocation -> {
            AttackContext ctx = invocation.getArgument(0);
            ctx.setAttackFailed(true);
            return null;
        }).when(attackHandler).process(any());
        when(attackChainBuilder.buildChain()).thenReturn(attackHandler);

        gameActionDispatcher.dispatch(state, p1Id, new DeclareAttack(0));

        verify(turnManager, never()).endTurn(any());
    }

    @Test
    void dispatch_UseAbility_WhenStrategyExists_ExecutesAndEmitsEvent() {
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(cardEffectStrategy);
        doAnswer(invocation -> {
            player1.getHand().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Drawn Card").build()));
            return null;
        }).when(cardEffectStrategy).execute(state, p1Id, cardDef, null, null);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new UseAbility((long) activePip.getInPlayId().hashCode(), 0));

        verify(cardEffectStrategy).execute(state, p1Id, cardDef, null, null);
        assertEquals(1, events.size());
        assertEquals("ABILITY_USED", events.get(0).getType());
        assertEquals("Used ability: Mystical Fire from Delphox", events.get(0).getMessage());
        assertTrue(state.getTurnFlags().isHasUsedAbility());
    }

    @Test
    void dispatch_UseAbility_WhenHandAlreadyHasSixOrMoreCards_EmitsNoDrawMessage() {
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        for (int i = 0; i < 6; i++) {
            player1.getHand().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Hand Card " + i).build()));
        }

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(cardEffectStrategy);
        // The real strategy is a no-op when hand already has 6+ cards; the mock simulates that by doing nothing.

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new UseAbility((long) activePip.getInPlayId().hashCode(), 0));

        assertEquals(1, events.size());
        assertEquals("ABILITY_USED", events.get(0).getType());
        assertEquals("Used ability: Mystical Fire from Delphox - you already have 6 or more cards in hand, no cards were drawn.", events.get(0).getMessage());
        assertTrue(state.getTurnFlags().isHasUsedAbility());
    }

    @Test
    void dispatch_UseAbility_WhenNoStrategyExists_EmitsFailedEvent() {
        AbilityDTO ability = AbilityDTO.builder().name("Forest's Curse").build();
        CardDTO cardDef = CardDTO.builder().name("Trevenant").abilities(List.of(ability)).build();

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenThrow(new IllegalArgumentException("No strategy"));

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new UseAbility((long) activePip.getInPlayId().hashCode(), 0));

        assertEquals(1, events.size());
        assertEquals("ABILITY_FAILED", events.get(0).getType());
    }

    @Test
    void dispatch_UseAbility_WhenAbilityIndexInvalid_NoEvents() {
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();

        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new UseAbility((long) activePip.getInPlayId().hashCode(), 5));

        assertTrue(events.isEmpty());
        verify(cardEffectStrategyResolver, never()).resolve(any());
    }

    @Test
    void dispatch_EndTurn() {
        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new EndTurn());

        verify(turnManager).endTurn(state);
        assertEquals(1, events.size());
        assertEquals("TURN_ENDED", events.get(0).getType());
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
    void dispatch_EvolvePokemon_OnBenchPokemon_PreservesDamageAndUpdatesHp() {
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

    @Test
    void dispatch_ResolveMulligan_MovesToPlacementWhenNoMoreMulligansNeeded() {
        state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.MULLIGAN_PENDING);

        when(mulliganService.needsMulligan(player1)).thenReturn(false);
        when(mulliganService.needsMulligan(player2)).thenReturn(false);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new ResolveMulligan(true));

        verify(mulliganService).applyMulligan(player1, player2);
        verify(gameSetupService, never()).finalizeSetup(any());
        assertEquals(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT, state.getStatus());
        assertEquals(2, events.size());
        assertEquals("MULLIGAN", events.get(0).getType());
        assertEquals("SETUP_PLACEMENT_PENDING", events.get(1).getType());
    }

    @Test
    void dispatch_SetupPlacement_DelegatesToSetupServiceAndEmitsEvent() {
        state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);

        List<GameEvent> events = gameActionDispatcher.dispatch(
                state, p1Id, new SetupPlacement("active-card-id", java.util.List.of("bench-1")));

        verify(gameSetupService).applyPlacement(state, p1Id, "active-card-id", java.util.List.of("bench-1"));
        assertEquals(1, events.size());
        assertEquals("SETUP_PLACEMENT", events.get(0).getType());
    }

    @Test
    void dispatch_SetupPlacement_EmitsFinalizedEventWhenBothPlayersReady() {
        state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);
        // Simulate the service finishing setup (both players placed) by flipping the status to ACTIVE
        doAnswer(invocation -> {
            state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE);
            return null;
        }).when(gameSetupService).applyPlacement(eq(state), eq(p1Id), any(), any());

        List<GameEvent> events = gameActionDispatcher.dispatch(
                state, p1Id, new SetupPlacement("active-card-id", java.util.List.of()));

        assertEquals(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE, state.getStatus());
        assertEquals(2, events.size());
        assertEquals("SETUP_PLACEMENT", events.get(0).getType());
        assertEquals("GAME_SETUP_FINALIZED", events.get(1).getType());
    }

    @Test
    void dispatch_ResolveMulligan_KeepsMulliganPendingWhenMulligansStillNeeded() {
        state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.MULLIGAN_PENDING);

        when(mulliganService.needsMulligan(player1)).thenReturn(true);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new ResolveMulligan(true));

        verify(mulliganService).applyMulligan(player1, player2);
        verify(gameSetupService, never()).finalizeSetup(any());
        assertEquals(ar.edu.utn.frc.tup.piii.enums.GameStatus.MULLIGAN_PENDING, state.getStatus());
        assertEquals(1, events.size());
        assertEquals("MULLIGAN", events.get(0).getType());
    }

    @Test
    void dispatch_Surrender_Player1Surrenders_Player2Wins() {
        state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p1Id, new Surrender());

        assertEquals(ar.edu.utn.frc.tup.piii.enums.GameStatus.FINISHED, state.getStatus());
        assertEquals(p2Id, state.getWinnerId());
        assertEquals(ar.edu.utn.frc.tup.piii.enums.VictoryType.SURRENDER, state.getVictoryType());
        assertEquals(1, events.size());
        assertEquals("GAME_FINISHED", events.get(0).getType());
    }

    @Test
    void dispatch_Surrender_Player2Surrenders_Player1Wins() {
        state.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE);

        List<GameEvent> events = gameActionDispatcher.dispatch(state, p2Id, new Surrender());

        assertEquals(ar.edu.utn.frc.tup.piii.enums.GameStatus.FINISHED, state.getStatus());
        assertEquals(p1Id, state.getWinnerId());
        assertEquals(ar.edu.utn.frc.tup.piii.enums.VictoryType.SURRENDER, state.getVictoryType());
        assertEquals(1, events.size());
        assertEquals("GAME_FINISHED", events.get(0).getType());
    }
}
