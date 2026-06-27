package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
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

class WaterPokemonAttacksTest {

    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private CoinFlipper coinFlipper;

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

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Blastoise-EX").hp(180).pokemonType(EnergyType.WATER).build()), 180, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Charmander").hp(60).pokemonType(EnergyType.FIRE).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        // Standard rules: Charmander has weakness to Water. We can check if needed.
        defender.setWeakness("WATER");

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = Mockito.mock(CoinFlipper.class);
    }

    @Test
    void testSplashBombAttackEffect() {
        SplashBombAttackEffect strategy = new SplashBombAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Splash Bomb"));

        // Coin is heads -> no damage to self
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Splash Bomb", 120);
        strategy.execute(context);
        assertEquals(0, attacker.getDamageCounters());

        // Coin is tails -> 30 damage (3 counters) to self
        when(coinFlipper.flipCoin()).thenReturn(false);
        context = new AttackContext(gameState, 1L, "Splash Bomb", 120);
        strategy.execute(context);
        assertEquals(3, attacker.getDamageCounters());
        assertEquals(150, attacker.getCurrentHp());
    }

    @Test
    void testClampCrushAttackEffect() {
        ClampCrushAttackEffect strategy = new ClampCrushAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Clamp Crush"));

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").build());
        defender.getAttachedEnergies().add(energy);

        // If coin flip tails
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext context = new AttackContext(gameState, 1L, "Clamp Crush", 30);
        strategy.execute(context);
        assertEquals(1, defender.getAttachedEnergies().size());

        // If coin flip heads
        when(coinFlipper.flipCoin()).thenReturn(true);
        context = new AttackContext(gameState, 1L, "Clamp Crush", 30);
        strategy.execute(context);
        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertEquals(1, player2.getDiscardPile().size());
        assertEquals(energy, player2.getDiscardPile().get(0));
    }

    @Test
    void testSpikeCannonAttackEffect() {
        SpikeCannonAttackEffect strategy = new SpikeCannonAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Spike Cannon"));
        assertTrue(strategy.isPreDamage());

        // Flip 3 heads and 2 tails
        when(coinFlipper.flipCoin()).thenReturn(true, true, false, true, false);
        AttackContext context = new AttackContext(gameState, 1L, "Spike Cannon", 30);
        strategy.execute(context);

        // 3 * 30 = 90 base damage
        assertEquals(90, context.getBaseDamage());
    }

    @Test
    void testRefreshAttackEffect() {
        RefreshAttackEffect strategy = new RefreshAttackEffect();
        assertTrue(strategy.supports("Refresh"));

        attacker.takeDamage(5); // 50 damage
        attacker.getConditions().add(SpecialCondition.POISONED);

        AttackContext context = new AttackContext(gameState, 1L, "Refresh", 0);
        strategy.execute(context);

        // Curar 30 de daño -> de 5 contadores pasa a 2 contadores (160 HP)
        assertEquals(2, attacker.getDamageCounters());
        assertEquals(160, attacker.getCurrentHp());
        assertTrue(attacker.getConditions().isEmpty());
    }

    @Test
    void testSpinyRushAttackEffect() {
        SpinyRushAttackEffect strategy = new SpinyRushAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Spiny Rush"));
        assertTrue(strategy.isPreDamage());

        // heads, heads, tails
        when(coinFlipper.flipCoin()).thenReturn(true, true, false);
        AttackContext context = new AttackContext(gameState, 1L, "Spiny Rush", 20);
        strategy.execute(context);

        // 20 + 20 * 2 = 60
        assertEquals(60, context.getBaseDamage());
    }

    @Test
    void testSeafaringAttackEffect() {
        SeafaringAttackEffect strategy = new SeafaringAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Seafaring"));

        CardInstance energy1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).supertype(CardSupertype.ENERGY).build());
        CardInstance energy2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).supertype(CardSupertype.ENERGY).build());
        player1.getDiscardPile().add(energy1);
        player1.getDiscardPile().add(energy2);

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Froakie").hp(50).build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay benchPk2 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Shellder").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(benchPk1);
        player1.getBench().add(benchPk2);

        // 2 heads, 1 tails
        when(coinFlipper.flipCoin()).thenReturn(true, false, true);

        AttackContext context = new AttackContext(gameState, 1L, "Seafaring", 0);
        
        // Target list prioritizes benchPk2 then benchPk1
        List<Long> targetIds = new ArrayList<>();
        targetIds.add((long) benchPk2.getInPlayId().hashCode());
        targetIds.add((long) benchPk1.getInPlayId().hashCode());
        context.setTargetPokemonIds(targetIds);

        strategy.execute(context);

        // energy1 goes to benchPk2 (first priority target)
        // energy2 goes to benchPk1 (second priority target)
        assertEquals(1, benchPk2.getAttachedEnergies().size());
        assertEquals(energy1, benchPk2.getAttachedEnergies().get(0));
        assertEquals(1, benchPk1.getAttachedEnergies().size());
        assertEquals(energy2, benchPk1.getAttachedEnergies().get(0));
    }

    @Test
    void testSeafaringAttackEffect_multipleHeads_singleTarget() {
        SeafaringAttackEffect strategy = new SeafaringAttackEffect(coinFlipper);

        CardInstance energy1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).supertype(CardSupertype.ENERGY).build());
        CardInstance energy2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).supertype(CardSupertype.ENERGY).build());
        player1.getDiscardPile().add(energy1);
        player1.getDiscardPile().add(energy2);

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Froakie").hp(50).build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay benchPk2 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Shellder").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(benchPk1);
        player1.getBench().add(benchPk2);

        // 2 heads, 1 tails
        when(coinFlipper.flipCoin()).thenReturn(true, false, true);

        AttackContext context = new AttackContext(gameState, 1L, "Seafaring", 0);
        
        // Target list has only benchPk2 (index 1 of bench, but the only chosen target)
        List<Long> targetIds = new ArrayList<>();
        targetIds.add((long) benchPk2.getInPlayId().hashCode());
        context.setTargetPokemonIds(targetIds);

        strategy.execute(context);

        // both energy1 and energy2 must go to benchPk2 (because it's the only selected target, so it is reused for the second heads)
        assertEquals(2, benchPk2.getAttachedEnergies().size());
        assertEquals(energy1, benchPk2.getAttachedEnergies().get(0));
        assertEquals(energy2, benchPk2.getAttachedEnergies().get(1));
        
        // benchPk1 must have no energies
        assertTrue(benchPk1.getAttachedEnergies().isEmpty());
    }

    @Test
    void testHydroPumpAttackEffect() {
        HydroPumpAttackEffect strategy = new HydroPumpAttackEffect();
        assertTrue(strategy.supports("Hydro Pump"));
        assertTrue(strategy.isPreDamage());

        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).build()));
        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).build()));
        // Rainbow energy also counts as water
        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Rainbow Energy").build()));
        // Grass energy does not count
        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.GRASS).build()));

        AttackContext context = new AttackContext(gameState, 1L, "Hydro Pump", 10);
        strategy.execute(context);

        // 10 + 20 * 3 = 70
        assertEquals(70, context.getBaseDamage());
    }

    @Test
    void testHydroBombardAttackEffect() {
        HydroBombardAttackEffect strategy = new HydroBombardAttackEffect();
        assertTrue(strategy.supports("Hydro Bombard"));

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Charmander").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay benchPk2 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Vulpix").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(benchPk1);
        player2.getBench().add(benchPk2);

        AttackContext context = new AttackContext(gameState, 1L, "Hydro Bombard", 120);
        
        List<Long> targetIds = new ArrayList<>();
        // Select benchPk2 specifically
        targetIds.add((long) benchPk2.getInPlayId().hashCode());
        context.setTargetPokemonIds(targetIds);

        strategy.execute(context);

        // benchPk2 was targeted -> deals 30 damage (3 counters)
        // benchPk1 was filled by fallback -> deals 30 damage (3 counters)
        assertEquals(3, benchPk2.getDamageCounters());
        assertEquals(3, benchPk1.getDamageCounters());
    }

    @Test
    void testRecycleAttackEffect() {
        RecycleAttackEffect strategy = new RecycleAttackEffect();
        assertTrue(strategy.supports("Recycle"));

        CardInstance card = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Froakie").build());
        player1.getDiscardPile().add(card);

        AttackContext context = new AttackContext(gameState, 1L, "Recycle", 0);
        strategy.execute(context);

        assertTrue(player1.getDiscardPile().isEmpty());
        assertEquals(1, player1.getDeck().size());
        assertEquals(card, player1.getDeck().peek());
    }

    @Test
    void testRecoverAttackEffect() {
        RecoverAttackEffect strategy = new RecoverAttackEffect();
        assertTrue(strategy.supports("Recover"));

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Water Energy").build());
        attacker.getAttachedEnergies().add(energy);
        attacker.takeDamage(10); // 100 damage (pasa a 80 HP)

        AttackContext context = new AttackContext(gameState, 1L, "Recover", 0);
        strategy.execute(context);

        // Discards energy and heals all damage
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertEquals(0, attacker.getDamageCounters());
        assertEquals(180, attacker.getCurrentHp());
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals(energy, player1.getDiscardPile().get(0));
    }

    @Test
    void testRecklessChargeAttackEffect() {
        RecklessChargeAttackEffect strategy = new RecklessChargeAttackEffect();
        assertTrue(strategy.supports("Reckless Charge"));

        AttackContext context = new AttackContext(gameState, 1L, "Reckless Charge", 30);
        strategy.execute(context);

        // 10 damage to self
        assertEquals(1, attacker.getDamageCounters());
        assertEquals(170, attacker.getCurrentHp());
    }

    @Test
    void testWaterSplashQuickAttackModifier() {
        QuickAttackDamageModifier strategy = new QuickAttackDamageModifier(coinFlipper);
        assertTrue(strategy.supports("Water Splash"));
        assertTrue(strategy.isPreDamage());

        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Water Splash", 10);
        strategy.execute(context);
        assertEquals(30, context.getBaseDamage());
    }

    @Test
    void testMistSlashDamageCalculator() {
        DamageCalculator damageCalculator = new DamageCalculator();

        // Standard attack "Hydro Pump" with base 50:
        // Charmander has Weakness to WATER, so damage is 50 * 2 = 100
        AttackContext context = new AttackContext(gameState, 1L, "Hydro Pump", 50);
        damageCalculator.calculate(context);
        assertEquals(100, context.getCalculatedDamage());

        // "Mist Slash" with base 50:
        // Bypasses weakness, so damage remains exactly 50!
        context = new AttackContext(gameState, 1L, "Mist Slash", 50);
        damageCalculator.calculate(context);
        assertEquals(50, context.getCalculatedDamage());
    }
}
