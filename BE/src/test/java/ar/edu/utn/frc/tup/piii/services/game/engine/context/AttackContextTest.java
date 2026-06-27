package ar.edu.utn.frc.tup.piii.services.game.engine.context;

import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttackContextTest {

    @Test
    void testAttackContextInitialization_Player1Attacking() {
        GameState gameState = new GameState();
        
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        PokemonInPlay activeP1 = new PokemonInPlay();
        p1.setActivePokemon(activeP1);
        gameState.setPlayer1State(p1);

        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        PokemonInPlay activeP2 = new PokemonInPlay();
        p2.setActivePokemon(activeP2);
        gameState.setPlayer2State(p2);

        AttackContext context = new AttackContext(gameState, 1L, "Tackle", 30, "No effect");

        assertEquals(gameState, context.getGameState());
        assertEquals(p1, context.getAttackerPlayer());
        assertEquals(p2, context.getDefenderPlayer());
        assertEquals(activeP1, context.getActiveAttacker());
        assertEquals(activeP2, context.getActiveDefender());
        assertEquals("Tackle", context.getAttackName());
        assertEquals(30, context.getBaseDamage());
        assertEquals("No effect", context.getEffectText());
    }

    @Test
    void testAttackContextInitialization_Player2Attacking() {
        GameState gameState = new GameState();
        
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        gameState.setPlayer1State(p1);

        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        gameState.setPlayer2State(p2);

        AttackContext context = new AttackContext(gameState, 2L, "Ember", 40);

        assertEquals(p2, context.getAttackerPlayer());
        assertEquals(p1, context.getDefenderPlayer());
        assertEquals("Ember", context.getAttackName());
        assertEquals(40, context.getBaseDamage());
        assertNull(context.getEffectText());
    }

    @Test
    void testAttackContextInitialization_Player1StateNull() {
        GameState gameState = new GameState();
        gameState.setPlayer1State(null); // Player 1 state is null

        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        PokemonInPlay activeP2 = new PokemonInPlay();
        p2.setActivePokemon(activeP2);
        gameState.setPlayer2State(p2);

        // This executes the 'else' branch of the constructor because Player 1 is null
        AttackContext context = new AttackContext(gameState, 2L, "Scratch", 10);

        assertEquals(p2, context.getAttackerPlayer());
        assertNull(context.getDefenderPlayer());
        assertEquals(activeP2, context.getActiveAttacker());
        assertNull(context.getActiveDefender());
    }

    @Test
    void testAttackContextInitialization_BothPlayersNull() {
        GameState gameState = new GameState();
        gameState.setPlayer1State(null);
        gameState.setPlayer2State(null);

        AttackContext context = new AttackContext(gameState, 1L, "Scratch", 10);

        assertNull(context.getAttackerPlayer());
        assertNull(context.getDefenderPlayer());
        assertNull(context.getActiveAttacker());
        assertNull(context.getActiveDefender());
    }

    @Test
    void testGettersAndSetters() {
        GameState gameState = new GameState();
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        gameState.setPlayer1State(p1);
        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        gameState.setPlayer2State(p2);

        AttackContext context = new AttackContext(gameState, 1L, "Punch", 20);

        context.setCalculatedDamage(50);
        context.setAttackFailed(true);
        context.setTurnEnded(true);
        context.setTargetPokemonId(10L);
        context.setChosenAttackIndex(1);
        context.setChooseOption(true);
        context.setTargetPokemonIds(List.of(100L, 200L));

        assertEquals(50, context.getCalculatedDamage());
        assertTrue(context.isAttackFailed());
        assertTrue(context.isTurnEnded());
        assertEquals(10L, context.getTargetPokemonId());
        assertEquals(1, context.getChosenAttackIndex());
        assertTrue(context.getChooseOption());
        assertEquals(List.of(100L, 200L), context.getTargetPokemonIds());
        assertNotNull(context.getEvents());
    }
}
