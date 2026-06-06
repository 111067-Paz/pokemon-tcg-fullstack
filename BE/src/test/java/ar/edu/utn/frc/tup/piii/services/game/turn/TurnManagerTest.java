package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.TurnFlags;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnManagerTest {

    private TurnManager turnManager;
    private GameState gameState;
    private PlayerState p1;
    private PlayerState p2;
    private TurnFlags turnFlags;

    @BeforeEach
    void setUp() {
        turnManager = new TurnManager();
        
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
    void endTurn() {
        gameState.setFirstTurnOfGame(true);
        turnManager.endTurn(gameState);

        assertEquals(2L, gameState.getActivePlayerId()); // Switches from P1 to P2
        assertEquals(2, gameState.getTurnNumber());       // Increments turn
        assertFalse(gameState.getTurnFlags().isHasDrawn()); // Resets turn flags
        assertFalse(gameState.getTurnFlags().isHasAttachedEnergy());
        assertFalse(gameState.isFirstTurnOfGame());       // First turn over
        assertEquals(TurnPhase.BETWEEN_TURNS, gameState.getTurnPhase()); // Transitions to BETWEEN_TURNS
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
}
