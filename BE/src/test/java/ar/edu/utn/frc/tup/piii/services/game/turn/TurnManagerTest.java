package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.TurnFlags;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TurnManagerTest {

    @Mock
    private StatusEffectManager statusEffectManager;

    @Mock
    private KnockoutService knockoutService;

    @Mock
    private VictoryConditionChecker victoryConditionChecker;

    @InjectMocks
    private TurnManager turnManager;

    private GameState gameState;
    private PlayerState p1;
    private PlayerState p2;
    private TurnFlags turnFlags;

    @BeforeEach
    void setUp() {
        p1 = new PlayerState();
        p1.setUserId(1L);
        
        p2 = new PlayerState();
        p2.setUserId(2L);
        
        turnFlags = new TurnFlags();
        turnFlags.setHasDrawn(true);
        turnFlags.setHasAttachedEnergy(true);
        
        gameState = new GameState();
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);
        gameState.setActivePlayerId(1L);
        gameState.setTurnFlags(turnFlags);
        gameState.setTurnPhase(TurnPhase.DRAW);
        gameState.setTurnNumber(1);
        gameState.setFirstTurnOfGame(true);
    }

    @Test
    void currentPhaseState_Draw() {
        gameState.setTurnPhase(TurnPhase.DRAW);
        TurnPhaseState state = turnManager.currentPhaseState(gameState);
        assertInstanceOf(DrawPhaseState.class, state);
        assertEquals(TurnPhase.DRAW, state.getPhase());
    }

    @Test
    void currentPhaseState_Main() {
        gameState.setTurnPhase(TurnPhase.MAIN);
        TurnPhaseState state = turnManager.currentPhaseState(gameState);
        assertInstanceOf(MainPhaseState.class, state);
        assertEquals(TurnPhase.MAIN, state.getPhase());
    }

    @Test
    void currentPhaseState_Attack() {
        gameState.setTurnPhase(TurnPhase.ATTACK);
        TurnPhaseState state = turnManager.currentPhaseState(gameState);
        assertInstanceOf(AttackPhaseState.class, state);
        assertEquals(TurnPhase.ATTACK, state.getPhase());
    }

    @Test
    void currentPhaseState_BetweenTurns() {
        gameState.setTurnPhase(TurnPhase.BETWEEN_TURNS);
        TurnPhaseState state = turnManager.currentPhaseState(gameState);
        assertInstanceOf(BetweenTurnsPhaseState.class, state);
        assertEquals(TurnPhase.BETWEEN_TURNS, state.getPhase());
    }

    @Test
    void startTurn_FirstTurnOfGame() {
        gameState.setFirstTurnOfGame(true);
        turnManager.startTurn(gameState);
        assertEquals(TurnPhase.MAIN, gameState.getTurnPhase()); // Skips draw phase
    }

    @Test
    void startTurn_NormalTurn() {
        gameState.setFirstTurnOfGame(false);
        turnManager.startTurn(gameState);
        assertEquals(TurnPhase.DRAW, gameState.getTurnPhase());
    }

    @Test
    void advancePhase() {
        turnManager.advancePhase(gameState, TurnPhase.ATTACK);
        assertEquals(TurnPhase.ATTACK, gameState.getTurnPhase());
    }

    @Test
    void endTurn_NoVictory() {
        when(victoryConditionChecker.check(gameState)).thenReturn(Optional.empty());

        gameState.setFirstTurnOfGame(true);
        turnManager.endTurn(gameState);

        verify(statusEffectManager, times(0)).processBetweenTurns(any()); // No active pokemon
        verify(knockoutService, times(1)).checkAndProcessKnockouts(gameState);

        assertEquals(2L, gameState.getActivePlayerId()); // Switches from P1 to P2
        assertEquals(2, gameState.getTurnNumber());       // Increments turn
        assertFalse(gameState.getTurnFlags().isHasDrawn()); // Resets turn flags
        assertFalse(gameState.getTurnFlags().isHasAttachedEnergy());
        assertFalse(gameState.isFirstTurnOfGame());       // First turn over
        assertEquals(TurnPhase.DRAW, gameState.getTurnPhase()); // Transitions to DRAW
    }

    @Test
    void endTurn_WithActivePokemon() {
        when(victoryConditionChecker.check(gameState)).thenReturn(Optional.empty());

        PokemonInPlay active1 = new PokemonInPlay();
        p1.setActivePokemon(active1);

        gameState.setFirstTurnOfGame(false);
        turnManager.endTurn(gameState);

        verify(statusEffectManager, times(1)).processBetweenTurns(active1);
        verify(knockoutService, times(1)).checkAndProcessKnockouts(gameState);
        assertEquals(TurnPhase.DRAW, gameState.getTurnPhase());
    }

    @Test
    void endTurn_OnlyProcessesEndingPlayerPokemon_NotOpponent() {
        when(victoryConditionChecker.check(gameState)).thenReturn(Optional.empty());

        PokemonInPlay p1Active = new PokemonInPlay();
        p1Active.setInPlayId(java.util.UUID.randomUUID());
        PokemonInPlay p2Active = new PokemonInPlay();
        p2Active.setInPlayId(java.util.UUID.randomUUID());
        p1.setActivePokemon(p1Active);
        p2.setActivePokemon(p2Active);

        gameState.setActivePlayerId(1L); // Termina el turno de p1
        gameState.setFirstTurnOfGame(false);

        turnManager.endTurn(gameState);

        verify(statusEffectManager, times(1)).processBetweenTurns(p1Active);
        verify(statusEffectManager, never()).processBetweenTurns(p2Active);
    }

    @Test
    void endTurn_Victory() {
        VictoryResult victoryResult = new VictoryResult(1L, ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES);
        when(victoryConditionChecker.check(gameState)).thenReturn(Optional.of(victoryResult));

        gameState.setFirstTurnOfGame(true);
        turnManager.endTurn(gameState);

        verify(knockoutService, times(1)).checkAndProcessKnockouts(gameState);

        assertEquals(GameStatus.FINISHED, gameState.getStatus());
        assertEquals(1L, gameState.getActivePlayerId()); // Does NOT switch player
        assertEquals(1, gameState.getTurnNumber());       // Does NOT increment turn
        assertEquals(TurnPhase.BETWEEN_TURNS, gameState.getTurnPhase()); // Stays in BETWEEN_TURNS
    }

    @Test
    void endTurn_AutoPromotesFirstBenchedPokemon_WhenActiveIsNull() {
        when(victoryConditionChecker.check(gameState)).thenReturn(Optional.empty());

        PokemonInPlay benched1 = new PokemonInPlay(java.util.UUID.randomUUID(), 60, false, "Charmander", "Fire");
        PokemonInPlay benched2 = new PokemonInPlay(java.util.UUID.randomUUID(), 60, false, "Pikachu", "Lightning");

        p1.setActivePokemon(null);
        p1.setBench(new java.util.ArrayList<>(java.util.List.of(benched1, benched2)));

        gameState.setActivePlayerId(1L);
        gameState.setFirstTurnOfGame(false);

        turnManager.endTurn(gameState);

        assertNotNull(p1.getActivePokemon());
        assertEquals(benched1, p1.getActivePokemon());
        assertTrue(benched1.isActive());
        assertEquals(1, p1.getBench().size());
        assertEquals(benched2, p1.getBench().get(0));
    }

    @Test
    void endTurn_DoesNotAutoPromoteOpponentBenchedPokemon_WhenActiveIsNull() {
        when(victoryConditionChecker.check(gameState)).thenReturn(Optional.empty());

        PokemonInPlay benched1 = new PokemonInPlay(java.util.UUID.randomUUID(), 60, false, "Charmander", "Fire");

        p1.setActivePokemon(new PokemonInPlay(java.util.UUID.randomUUID(), 60, false, "Squirtle", "Water"));

        p2.setActivePokemon(null);
        p2.setBench(new java.util.ArrayList<>(java.util.List.of(benched1)));

        gameState.setActivePlayerId(1L);
        gameState.setFirstTurnOfGame(false);

        turnManager.endTurn(gameState);

        assertNull(p2.getActivePokemon());
        assertEquals(1, p2.getBench().size());
        assertEquals(benched1, p2.getBench().get(0));
    }



    @Test
    void drawPhaseState_Capabilities() {
        TurnPhaseState state = new DrawPhaseState();
        assertTrue(state.canDraw());
        assertFalse(state.canPlayBasicPokemon());
        assertFalse(state.canEvolve());
        assertFalse(state.canAttachEnergy());
        assertFalse(state.canPlayTrainer());
        assertFalse(state.canRetreat());
        assertFalse(state.canUseAbility());
        assertFalse(state.canAttack());
        assertFalse(state.canEndTurn());
    }

    @Test
    void mainPhaseState_Capabilities() {
        TurnPhaseState state = new MainPhaseState();
        assertFalse(state.canDraw());
        assertTrue(state.canPlayBasicPokemon());
        assertTrue(state.canEvolve());
        assertTrue(state.canAttachEnergy());
        assertTrue(state.canPlayTrainer());
        assertTrue(state.canRetreat());
        assertTrue(state.canUseAbility());
        assertTrue(state.canAttack());
        assertTrue(state.canEndTurn());
    }

    @Test
    void attackPhaseState_Capabilities() {
        TurnPhaseState state = new AttackPhaseState();
        assertFalse(state.canDraw());
        assertFalse(state.canPlayBasicPokemon());
        assertFalse(state.canEvolve());
        assertFalse(state.canAttachEnergy());
        assertFalse(state.canPlayTrainer());
        assertFalse(state.canRetreat());
        assertFalse(state.canUseAbility());
        assertTrue(state.canAttack());
        assertFalse(state.canEndTurn());
    }

    @Test
    void betweenTurnsPhaseState_Capabilities() {
        TurnPhaseState state = new BetweenTurnsPhaseState();
        assertFalse(state.canDraw());
        assertFalse(state.canPlayBasicPokemon());
        assertFalse(state.canEvolve());
        assertFalse(state.canAttachEnergy());
        assertFalse(state.canPlayTrainer());
        assertFalse(state.canRetreat());
        assertFalse(state.canUseAbility());
        assertFalse(state.canAttack());
        assertFalse(state.canEndTurn());
    }

    @Test
    void testDisabledAttackIndexPersistenceAndReset() {
        when(victoryConditionChecker.check(gameState)).thenReturn(Optional.empty());

        PokemonInPlay p1Active = new PokemonInPlay();
        p1Active.setDisabledAttackIndex(1); // P1 has a disabled attack
        PokemonInPlay p2Active = new PokemonInPlay();
        p2Active.setDisabledAttackIndex(null);
        p1.setActivePokemon(p1Active);
        p2.setActivePokemon(p2Active);

        // Turn is currently P1's turn
        gameState.setActivePlayerId(1L);
        gameState.setFirstTurnOfGame(false);

        // P1 ends turn. It becomes P2's turn.
        turnManager.endTurn(gameState);

        // Since it transitioned to P2's turn:
        // P1 is oldActivePlayer (their turn ended), so P1's disabledAttackIndex should be reset to null.
        // P2 is newActivePlayer (their turn is starting), so P2's disabledAttackIndex should remain untouched.
        assertNull(p1Active.getDisabledAttackIndex());
        assertNull(p2Active.getDisabledAttackIndex());

        // Now suppose P2 active gets disabled index 0 during P2's turn
        p2Active.setDisabledAttackIndex(0);
        
        // P2 ends turn. It becomes P1's turn.
        gameState.setActivePlayerId(2L);
        turnManager.endTurn(gameState);

        // P2 is oldActivePlayer (their turn ended), so P2's disabledAttackIndex should be reset to null.
        assertNull(p2Active.getDisabledAttackIndex());
    }
}

