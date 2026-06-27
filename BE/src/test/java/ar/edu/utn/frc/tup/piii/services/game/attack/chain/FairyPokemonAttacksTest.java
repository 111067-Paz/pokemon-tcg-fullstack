package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class FairyPokemonAttacksTest {

    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private CoinFlipper coinFlipper;
    private StatusEffectManager statusEffectManager;

    @BeforeEach
    void setUp() {
        gameState = new GameState();
        player1 = new PlayerState();
        player1.setUserId(1L);
        player1.setHand(new ArrayList<>());
        player1.setDeck(new ArrayDeque<>());
        player1.setDiscardPile(new ArrayList<>());
        player1.setBench(new ArrayList<>());

        player2 = new PlayerState();
        player2.setUserId(2L);
        player2.setHand(new ArrayList<>());
        player2.setDeck(new ArrayDeque<>());
        player2.setDiscardPile(new ArrayList<>());
        player2.setBench(new ArrayList<>());

        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setActivePlayerId(1L);

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Xerneas").hp(130).pokemonType(EnergyType.FAIRY).build()), 130, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Jigglypuff").hp(60).pokemonType(EnergyType.FAIRY).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = Mockito.mock(CoinFlipper.class);
        statusEffectManager = Mockito.mock(StatusEffectManager.class);
    }

    @Test
    void testHeartfeltSongAttackEffect() {
        HeartfeltSongAttackEffect strategy = new HeartfeltSongAttackEffect();
        assertTrue(strategy.supports("Heartfelt Song"));
        assertFalse(strategy.isPreDamage());

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).name("Fairy Energy").build());
        defender.getAttachedEnergies().add(energy);

        AttackContext context = new AttackContext(gameState, 1L, "Heartfelt Song", 0);
        strategy.execute(context);

        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertEquals(1, player2.getDiscardPile().size());
        assertEquals(energy, player2.getDiscardPile().get(0));
    }

    @Test
    void testGatherEnergyAttackEffect() {
        GatherEnergyAttackEffect strategy = new GatherEnergyAttackEffect();
        assertTrue(strategy.supports("Gather Energy"));
        assertFalse(strategy.isPreDamage());

        CardInstance basicEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).isBasic(true).name("Fairy Energy").build());
        CardInstance nonBasicEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).isBasic(false).name("Special Energy").build());
        
        player1.getDeck().add(nonBasicEnergy);
        player1.getDeck().add(basicEnergy);

        AttackContext context = new AttackContext(gameState, 1L, "Gather Energy", 0);
        context.setTargetPokemonId((long) attacker.getInPlayId().hashCode());
        strategy.execute(context);

        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(basicEnergy, attacker.getAttachedEnergies().get(0));
        assertEquals(1, player1.getDeck().size());
        assertEquals(nonBasicEnergy, player1.getDeck().peek());
    }

    @Test
    void testHocusPinkusAttackEffect() {
        HocusPinkusAttackEffect strategy = new HocusPinkusAttackEffect();
        assertTrue(strategy.supports("Hocus Pinkus"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Hocus Pinkus", 60);
        strategy.execute(context);

        assertTrue(defender.isAttackBlocked());
    }

    @Test
    void testBalloonBarrageAttackEffect() {
        BalloonBarrageAttackEffect strategy = new BalloonBarrageAttackEffect();
        assertTrue(strategy.supports("Balloon Barrage"));
        assertTrue(strategy.isPreDamage());

        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).build()));
        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).build()));

        AttackContext context = new AttackContext(gameState, 1L, "Balloon Barrage", 20);
        strategy.execute(context);

        assertEquals(40, context.getBaseDamage());
    }

    @Test
    void testDoubleEdgeAttackEffect() {
        DoubleEdgeAttackEffect strategy = new DoubleEdgeAttackEffect();
        assertTrue(strategy.supports("Double-edge"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Double-edge", 90);
        strategy.execute(context);

        assertEquals(1, attacker.getDamageCounters());
        assertEquals(120, attacker.getCurrentHp());
    }

    @Test
    void testMassageAttackEffect() {
        MassageAttackEffect strategy = new MassageAttackEffect();
        assertTrue(strategy.supports("Massage"));
        assertFalse(strategy.isPreDamage());

        PokemonInPlay benchPk = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Spritzee").hp(50).build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        benchPk.takeDamage(4); // 40 damage
        player1.getBench().add(benchPk);

        AttackContext context = new AttackContext(gameState, 1L, "Massage", 0);
        context.setTargetPokemonId((long) benchPk.getInPlayId().hashCode());
        strategy.execute(context);

        assertEquals(0, benchPk.getDamageCounters());
        assertEquals(50, benchPk.getCurrentHp());
    }

    @Test
    void testSlapDownAttackEffect() {
        SlapDownAttackEffect strategy = new SlapDownAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Slap Down"));
        assertTrue(strategy.isPreDamage());

        // 2 heads -> 80 damage
        when(coinFlipper.flipCoin()).thenReturn(true, true);
        AttackContext context = new AttackContext(gameState, 1L, "Slap Down", 40);
        strategy.execute(context);
        assertEquals(80, context.getBaseDamage());

        // 1 heads, 1 tails -> 60 damage
        when(coinFlipper.flipCoin()).thenReturn(true, false);
        context = new AttackContext(gameState, 1L, "Slap Down", 40);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());

        // 0 heads -> 40 damage
        when(coinFlipper.flipCoin()).thenReturn(false, false);
        context = new AttackContext(gameState, 1L, "Slap Down", 40);
        strategy.execute(context);
        assertEquals(40, context.getBaseDamage());
    }

    @Test
    void testSweetScentAttackEffect() {
        SweetScentAttackEffect strategy = new SweetScentAttackEffect();
        assertTrue(strategy.supports("Sweet Scent"));
        assertFalse(strategy.isPreDamage());

        attacker.takeDamage(3); // 30 damage

        AttackContext context = new AttackContext(gameState, 1L, "Sweet Scent", 0);
        strategy.execute(context);

        assertEquals(1, attacker.getDamageCounters()); // 30 - 20 = 10 damage left (1 counter)
        assertEquals(120, attacker.getCurrentHp());
    }

    @Test
    void testDrainingKissAttackEffect() {
        DrainingKissAttackEffect strategy = new DrainingKissAttackEffect();
        assertTrue(strategy.supports("Draining Kiss"));
        assertTrue(strategy.supports("Drain Kiss"));
        assertFalse(strategy.isPreDamage());

        attacker.takeDamage(4); // 40 damage

        AttackContext context = new AttackContext(gameState, 1L, "Draining Kiss", 30);
        strategy.execute(context);

        assertEquals(1, attacker.getDamageCounters()); // 40 - 30 = 10 damage left (1 counter)
        assertEquals(120, attacker.getCurrentHp());
    }

    @Test
    void testGeomancyAttackEffect() {
        GeomancyAttackEffect strategy = new GeomancyAttackEffect();
        assertTrue(strategy.supports("Geomancy"));
        assertFalse(strategy.isPreDamage());

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Spritzee").hp(50).build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay benchPk2 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Swirlix").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(benchPk1);
        player1.getBench().add(benchPk2);

        CardInstance fairyEnergy1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).energyType(EnergyType.FAIRY).name("Fairy Energy").build());
        CardInstance fairyEnergy2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).energyType(EnergyType.FAIRY).name("Fairy Energy").build());
        player1.getDeck().add(fairyEnergy1);
        player1.getDeck().add(fairyEnergy2);

        AttackContext context = new AttackContext(gameState, 1L, "Geomancy", 0);
        context.setTargetPokemonIds(List.of((long) benchPk1.getInPlayId().hashCode(), (long) benchPk2.getInPlayId().hashCode()));
        strategy.execute(context);

        assertEquals(1, benchPk1.getAttachedEnergies().size());
        assertEquals(fairyEnergy1, benchPk1.getAttachedEnergies().get(0));
        assertEquals(1, benchPk2.getAttachedEnergies().size());
        assertEquals(fairyEnergy2, benchPk2.getAttachedEnergies().get(0));
        assertTrue(player1.getDeck().isEmpty());
    }

    @Test
    void testRainbowSpearAttackEffect() {
        RainbowSpearAttackEffect strategy = new RainbowSpearAttackEffect();
        assertTrue(strategy.supports("Rainbow Spear"));
        assertFalse(strategy.isPreDamage());

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).name("Fairy Energy").build());
        attacker.getAttachedEnergies().add(energy);

        AttackContext context = new AttackContext(gameState, 1L, "Rainbow Spear", 100);
        strategy.execute(context);

        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals(energy, player1.getDiscardPile().get(0));
    }

    @Test
    void testBreakThroughAttackEffect() {
        BreakThroughAttackEffect strategy = new BreakThroughAttackEffect();
        assertTrue(strategy.supports("Break Through"));
        assertFalse(strategy.isPreDamage());

        PokemonInPlay benchPk = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Swirlix").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(benchPk);

        AttackContext context = new AttackContext(gameState, 1L, "Break Through", 60);
        context.setTargetPokemonId((long) benchPk.getInPlayId().hashCode());
        strategy.execute(context);

        assertEquals(3, benchPk.getDamageCounters()); // 30 damage
        assertEquals(30, benchPk.getCurrentHp());
    }

    @Test
    void testXBlastAttackEffect() {
        XBlastAttackEffect strategy = new XBlastAttackEffect();
        assertTrue(strategy.supports("X Blast"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "X Blast", 140);
        strategy.execute(context);

        assertEquals(2, attacker.getXBlastDisabledTurnsLeft());
    }
}
