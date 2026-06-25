package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SelectionHandlerTest {

    private SelectionHandler selectionHandler;
    private CoinFlipper coinFlipper;
    private AttackContext attackContext;
    private AttackHandler nextHandler;
    private PlayerState p1;
    private PlayerState p2;

    @BeforeEach
    void setUp() {
        coinFlipper = mock(CoinFlipper.class);
        selectionHandler = new SelectionHandler(coinFlipper);
        nextHandler = mock(AttackHandler.class);
        selectionHandler.setNextHandler(nextHandler);
        p1 = new PlayerState();
        p1.setUserId(1L);
        p1.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Charmander", "Fire"));

        p2 = new PlayerState();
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

    @Test
    void process_LuringGlow_WithValidTarget_SwapsDefenderActiveAndBench() {
        PokemonInPlay defenderActive = p2.getActivePokemon();
        PokemonInPlay benchTarget = new PokemonInPlay(UUID.randomUUID(), 70, false, "Squirtle", "Water");
        p2.getBench().add(benchTarget);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Luring Glow", 0);
        ctx.setTargetPokemonId((long) benchTarget.getInPlayId().hashCode());

        selectionHandler.process(ctx);

        assertEquals(benchTarget, p2.getActivePokemon());
        assertTrue(benchTarget.isActive());
        assertFalse(defenderActive.isActive());
        assertTrue(p2.getBench().contains(defenderActive));
        assertFalse(p2.getBench().contains(benchTarget));
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_LuringGlow_WithoutTarget_DoesNothing() {
        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Luring Glow", 0);

        selectionHandler.process(ctx);

        assertEquals(p1.getActivePokemon(), ctx.getActiveAttacker());
        assertEquals(p2.getActivePokemon(), ctx.getActiveDefender());
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_LuringGlow_WithInvalidTarget_DoesNothing() {
        PokemonInPlay defenderActive = p2.getActivePokemon();
        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Luring Glow", 0);
        ctx.setTargetPokemonId(999L);

        selectionHandler.process(ctx);

        assertEquals(defenderActive, p2.getActivePokemon());
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_KnockBack_WithDefenderBench_AutoPicksFirstBenchPokemon() {
        PokemonInPlay defenderActive = p2.getActivePokemon();
        PokemonInPlay benchTarget = new PokemonInPlay(UUID.randomUUID(), 70, false, "Squirtle", "Water");
        p2.getBench().add(benchTarget);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Knock Back", 0);

        selectionHandler.process(ctx);

        assertEquals(benchTarget, p2.getActivePokemon());
        assertTrue(p2.getBench().contains(defenderActive));
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_RapidSpin_SwitchesBothAttackerAndDefender() {
        PokemonInPlay attackerActive = p1.getActivePokemon();
        PokemonInPlay attackerBenchTarget = new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass");
        p1.getBench().add(attackerBenchTarget);

        PokemonInPlay defenderActive = p2.getActivePokemon();
        PokemonInPlay defenderBenchTarget = new PokemonInPlay(UUID.randomUUID(), 70, false, "Squirtle", "Water");
        p2.getBench().add(defenderBenchTarget);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Rapid Spin", 0);
        ctx.setTargetPokemonId((long) attackerBenchTarget.getInPlayId().hashCode());

        selectionHandler.process(ctx);

        assertEquals(attackerBenchTarget, p1.getActivePokemon());
        assertTrue(p1.getBench().contains(attackerActive));
        assertEquals(defenderBenchTarget, p2.getActivePokemon());
        assertTrue(p2.getBench().contains(defenderActive));
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_Bounce_CoinFlipHeads_SwitchesAttacker() {
        PokemonInPlay attackerActive = p1.getActivePokemon();
        PokemonInPlay attackerBenchTarget = new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass");
        p1.getBench().add(attackerBenchTarget);

        when(coinFlipper.flipCoin()).thenReturn(true);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Bounce", 0);
        ctx.setTargetPokemonId((long) attackerBenchTarget.getInPlayId().hashCode());

        selectionHandler.process(ctx);

        assertEquals(attackerBenchTarget, p1.getActivePokemon());
        assertTrue(p1.getBench().contains(attackerActive));
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_Bounce_CoinFlipTails_DoesNotSwitch() {
        PokemonInPlay attackerActive = p1.getActivePokemon();
        PokemonInPlay attackerBenchTarget = new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass");
        p1.getBench().add(attackerBenchTarget);

        when(coinFlipper.flipCoin()).thenReturn(false);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Bounce", 0);
        ctx.setTargetPokemonId((long) attackerBenchTarget.getInPlayId().hashCode());

        selectionHandler.process(ctx);

        assertEquals(attackerActive, p1.getActivePokemon());
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_EnergyGlide_WhenEnergyAttachedThisTurn_SwitchesAttacker() {
        PokemonInPlay attackerActive = p1.getActivePokemon();
        PokemonInPlay attackerBenchTarget = new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass");
        p1.getBench().add(attackerBenchTarget);

        attackContext.getGameState().getTurnFlags().setHasAttachedEnergy(true);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Energy Glide", 0);
        ctx.setTargetPokemonId((long) attackerBenchTarget.getInPlayId().hashCode());

        selectionHandler.process(ctx);

        assertEquals(attackerBenchTarget, p1.getActivePokemon());
        assertTrue(p1.getBench().contains(attackerActive));
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_EnergyGlide_WhenNoEnergyAttachedThisTurn_DoesNotSwitch() {
        PokemonInPlay attackerActive = p1.getActivePokemon();
        PokemonInPlay attackerBenchTarget = new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass");
        p1.getBench().add(attackerBenchTarget);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Energy Glide", 0);
        ctx.setTargetPokemonId((long) attackerBenchTarget.getInPlayId().hashCode());

        selectionHandler.process(ctx);

        assertEquals(attackerActive, p1.getActivePokemon());
        verify(nextHandler, times(1)).process(ctx);
    }

    @Test
    void process_RapidSpin_WithTargetPokemonIds_SwitchesBothAttackerAndDefender() {
        PokemonInPlay attackerActive = p1.getActivePokemon();
        PokemonInPlay attackerBenchTarget = new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass");
        p1.getBench().add(attackerBenchTarget);

        PokemonInPlay defenderActive = p2.getActivePokemon();
        PokemonInPlay defenderBenchTarget = new PokemonInPlay(UUID.randomUUID(), 70, false, "Squirtle", "Water");
        p2.getBench().add(defenderBenchTarget);

        AttackContext ctx = new AttackContext(attackContext.getGameState(), 1L, "Rapid Spin", 0);
        
        java.util.List<Long> targetIds = new java.util.ArrayList<>();
        targetIds.add((long) attackerBenchTarget.getInPlayId().hashCode());
        targetIds.add((long) defenderBenchTarget.getInPlayId().hashCode());
        ctx.setTargetPokemonIds(targetIds);

        selectionHandler.process(ctx);

        assertEquals(attackerBenchTarget, p1.getActivePokemon());
        assertTrue(p1.getBench().contains(attackerActive));
        assertEquals(defenderBenchTarget, p2.getActivePokemon());
        assertTrue(p2.getBench().contains(defenderActive));
        verify(nextHandler, times(1)).process(ctx);
    }
}
