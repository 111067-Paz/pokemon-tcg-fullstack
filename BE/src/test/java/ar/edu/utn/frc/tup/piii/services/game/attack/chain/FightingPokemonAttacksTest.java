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
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FightingPokemonAttacksTest {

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

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Machop").hp(60).pokemonType(EnergyType.FIGHTING).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Sandshrew").hp(60).pokemonType(EnergyType.FIGHTING).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = mock(CoinFlipper.class);
        statusEffectManager = new StatusEffectManager(coinFlipper);
    }

    @Test
    void testMineAttackEffect() {
        MineAttackEffect strategy = new MineAttackEffect();
        assertTrue(strategy.supports("Mine"));
        assertFalse(strategy.isPreDamage());

        CardInstance card1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fighting Energy").build());
        CardInstance card2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Rhyhorn").build());
        player2.getDeck().add(card1);
        player2.getDeck().add(card2);

        AttackContext context = new AttackContext(gameState, 1L, "Mine", 0);
        strategy.execute(context);

        assertFalse(player2.getDeck().isEmpty());
        // Verify deck shuffled (contains same elements but shuffle was invoked)
        assertEquals(2, player2.getDeck().size());
        assertTrue(player2.getDeck().contains(card1));
        assertTrue(player2.getDeck().contains(card2));
    }

    @Test
    void testEarthquakeAttackEffect() {
        EarthquakeAttackEffect strategy = new EarthquakeAttackEffect();
        assertTrue(strategy.supports("Earthquake"));
        assertFalse(strategy.isPreDamage());

        PokemonInPlay benchPk = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Rhyhorn").hp(80).build()), 80, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(benchPk);

        AttackContext context = new AttackContext(gameState, 1L, "Earthquake", 60);
        strategy.execute(context);

        assertEquals(1, benchPk.getDamageCounters());
        assertEquals(70, benchPk.getCurrentHp());
    }

    @Test
    void testRockTombAttackEffect() {
        RockTombAttackEffect strategy = new RockTombAttackEffect();
        assertTrue(strategy.supports("Rock Tomb"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Rock Tomb", 30);
        strategy.execute(context);

        assertTrue(defender.isRetreatBlocked());
    }

    @Test
    void testDigOutAttackEffect() {
        DigOutAttackEffect strategy = new DigOutAttackEffect();
        assertTrue(strategy.supports("Dig Out"));
        assertFalse(strategy.isPreDamage());

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fighting Energy").supertype(CardSupertype.ENERGY).energyType(EnergyType.FIGHTING).build());
        player1.getDeck().add(energy);

        AttackContext context = new AttackContext(gameState, 1L, "Dig Out", 10);
        strategy.execute(context);

        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(energy, attacker.getAttachedEnergies().get(0));

        // Dig out with non-energy card
        CardInstance pokemon = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Rhyhorn").supertype(CardSupertype.POKEMON).build());
        player1.getDeck().add(pokemon);

        strategy.execute(context);
        assertTrue(player1.getDiscardPile().contains(pokemon));
    }

    @Test
    void testMadMountainAttackEffect() {
        MadMountainAttackEffect strategy = new MadMountainAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Mad Mountain"));
        assertFalse(strategy.isPreDamage());

        attacker.setDamageCounters(3);
        for (int i = 0; i < 5; i++) {
            player2.getDeck().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Card " + i).build()));
        }

        // Heads and heads
        when(coinFlipper.flipCoin()).thenReturn(true);

        AttackContext context = new AttackContext(gameState, 1L, "Mad Mountain", 0);
        strategy.execute(context);

        assertEquals(3, player2.getDiscardPile().size());
        assertEquals(2, player2.getDeck().size());

        // Tails and heads (no discard)
        player2.getDiscardPile().clear();
        when(coinFlipper.flipCoin()).thenReturn(false).thenReturn(true);
        strategy.execute(context);
        assertEquals(0, player2.getDiscardPile().size());
    }

    @Test
    void testRockBlastAttackEffect() {
        RockBlastAttackEffect strategy = new RockBlastAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Rock Blast"));
        assertTrue(strategy.isPreDamage());

        CardInstance energy1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fighting Energy").supertype(CardSupertype.ENERGY).energyType(EnergyType.FIGHTING).build());
        CardInstance energy2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fighting Energy").supertype(CardSupertype.ENERGY).energyType(EnergyType.FIGHTING).build());
        attacker.getAttachedEnergies().add(energy1);
        attacker.getAttachedEnergies().add(energy2);

        // heads, heads -> 100 damage
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Rock Blast", 0);
        strategy.execute(context);
        assertEquals(100, context.getBaseDamage());
    }

    @Test
    void testRockWreckerAttackEffect() {
        RockWreckerAttackEffect strategy = new RockWreckerAttackEffect();
        assertTrue(strategy.supports("Rock Wrecker"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Rock Wrecker", 130);
        strategy.execute(context);

        assertTrue(attacker.isAttackBlocked());
    }

    @Test
    void testDoubleDrawAttackEffect() {
        DoubleDrawAttackEffect strategy = new DoubleDrawAttackEffect();
        assertTrue(strategy.supports("Double Draw"));
        assertFalse(strategy.isPreDamage());

        for (int i = 0; i < 3; i++) {
            player1.getDeck().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Card " + i).build()));
        }

        AttackContext context = new AttackContext(gameState, 1L, "Double Draw", 0);
        strategy.execute(context);

        assertEquals(2, player1.getHand().size());
        assertEquals(1, player1.getDeck().size());
    }

    @Test
    void testMoonblastAttackEffect() {
        MoonblastAttackEffect strategy = new MoonblastAttackEffect();
        assertTrue(strategy.supports("Moonblast"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Moonblast", 30);
        strategy.execute(context);

        assertTrue(defender.isMoonblastEffectActive());
    }

    @Test
    void testCosmicSpinAttackEffect() {
        CosmicSpinAttackEffect strategy = new CosmicSpinAttackEffect();
        assertTrue(strategy.supports("Cosmic Spin"));
        assertTrue(strategy.isPreDamage());

        // Without Lunatone
        AttackContext context = new AttackContext(gameState, 1L, "Cosmic Spin", 10);
        strategy.execute(context);
        assertEquals(10, context.getBaseDamage());

        // With Lunatone
        PokemonInPlay lunatone = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Lunatone").build()), 80, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(lunatone);
        strategy.execute(context);
        assertEquals(40, context.getBaseDamage());
    }

    @Test
    void testPummelAttackEffect() {
        PummelAttackEffect strategy = new PummelAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Pummel"));
        assertTrue(strategy.isPreDamage());

        // heads -> +20
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Pummel", 20);
        strategy.execute(context);
        assertEquals(40, context.getBaseDamage());

        // tails -> no change
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext context2 = new AttackContext(gameState, 1L, "Pummel", 20);
        strategy.execute(context2);
        assertEquals(20, context2.getBaseDamage());
    }

    @Test
    void testWakeUpSlapAttackEffect() {
        WakeUpSlapAttackEffect strategy = new WakeUpSlapAttackEffect();
        assertTrue(strategy.supports("Wake-Up Slap"));
        assertTrue(strategy.isPreDamage());

        // Defender has no special condition
        AttackContext context = new AttackContext(gameState, 1L, "Wake-Up Slap", 30);
        strategy.execute(context);
        assertEquals(30, context.getBaseDamage());

        // Defender is poisoned
        defender.getConditions().add(SpecialCondition.POISONED);
        strategy.execute(context);
        assertEquals(90, context.getBaseDamage());
        assertTrue(defender.getConditions().isEmpty());
    }

    @Test
    void testDynamicPunchAttackEffect() {
        DynamicPunchAttackEffect strategy = new DynamicPunchAttackEffect(coinFlipper, statusEffectManager);
        assertTrue(strategy.supports("Dynamic Punch"));
        assertTrue(strategy.isPreDamage());

        // Heads -> +40 and confused
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Dynamic Punch", 60);
        strategy.execute(context);
        assertEquals(100, context.getBaseDamage());
        assertTrue(defender.getConditions().contains(SpecialCondition.CONFUSED));

        // Tails -> no change
        defender.getConditions().clear();
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext context2 = new AttackContext(gameState, 1L, "Dynamic Punch", 60);
        strategy.execute(context2);
        assertEquals(60, context2.getBaseDamage());
        assertFalse(defender.getConditions().contains(SpecialCondition.CONFUSED));
    }

    @Test
    void testDamageCalculatorMoonblastAndRockWrecker() {
        DamageCalculator calculator = new DamageCalculator();

        // 1. Moonblast Active modifier (-20)
        attacker.setMoonblastEffectActive(true);
        AttackContext context1 = new AttackContext(gameState, 1L, "Punch", 50);
        calculator.calculate(context1);
        // base 50 - 20 (moonblast) = 30 (3 counters)
        assertEquals(30, context1.getCalculatedDamage());

        // 2. Rock Wrecker bypasses weakness/resistance
        attacker.setMoonblastEffectActive(false);
        // Set defender type to something, attacker to FIGHTING
        // Let's set defender's weakness to FIGHTING
        defender.setWeakness("FIGHTING");
        defender.setWeaknessMult(2);

        // Normal attack with weakness
        AttackContext context2 = new AttackContext(gameState, 1L, "Punch", 50);
        calculator.calculate(context2);
        // base 50 * 2 = 100
        assertEquals(100, context2.getCalculatedDamage());

        // Rock Wrecker attack (bypasses weakness)
        AttackContext context3 = new AttackContext(gameState, 1L, "Rock Wrecker", 130);
        calculator.calculate(context3);
        // base 130 (no weakness multiplication) = 130
        assertEquals(130, context3.getCalculatedDamage());
    }

    @Test
    void testHammerArmAttackEffect() {
        HammerArmAttackEffect strategy = new HammerArmAttackEffect();
        assertTrue(strategy.supports("Hammer Arm"));
        assertFalse(strategy.isPreDamage());

        CardInstance card = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Energy").build());
        player2.getDeck().add(card);

        AttackContext context = new AttackContext(gameState, 1L, "Hammer Arm", 60);
        strategy.execute(context);

        assertTrue(player2.getDeck().isEmpty());
        assertTrue(player2.getDiscardPile().contains(card));
    }

    @Test
    void testTurnManagerResetsMoonblastEffect() {
        StatusEffectManager mockStatus = mock(StatusEffectManager.class);
        KnockoutService mockKO = mock(KnockoutService.class);
        VictoryConditionChecker mockVictory = mock(VictoryConditionChecker.class);

        TurnManager turnManager = new TurnManager(mockStatus, mockKO, mockVictory);

        when(mockVictory.check(any())).thenReturn(Optional.empty());

        // Player 1 ends turn. Active player is player 1.
        gameState.setActivePlayerId(1L);
        attacker.setMoonblastEffectActive(true);

        turnManager.endTurn(gameState);

        // Since turn ends, player switches to 2L, and player 1 is oldActivePlayer.
        // OldActivePlayer's active pokemon should have moonblastEffectActive reset to false.
        assertFalse(attacker.isMoonblastEffectActive());
    }

    @Test
    void testTurnManagerPreservesAttackBlockedIfAttacked() {
        StatusEffectManager mockStatus = mock(StatusEffectManager.class);
        KnockoutService mockKO = mock(KnockoutService.class);
        VictoryConditionChecker mockVictory = mock(VictoryConditionChecker.class);

        TurnManager turnManager = new TurnManager(mockStatus, mockKO, mockVictory);
        when(mockVictory.check(any())).thenReturn(Optional.empty());

        gameState.setActivePlayerId(1L);
        gameState.getTurnFlags().setHasAttacked(true);
        attacker.setAttackBlocked(true);

        turnManager.endTurn(gameState);

        assertTrue(attacker.isAttackBlocked());
    }

    @Test
    void testTurnManagerResetsAttackBlockedIfNotAttacked() {
        StatusEffectManager mockStatus = mock(StatusEffectManager.class);
        KnockoutService mockKO = mock(KnockoutService.class);
        VictoryConditionChecker mockVictory = mock(VictoryConditionChecker.class);

        TurnManager turnManager = new TurnManager(mockStatus, mockKO, mockVictory);
        when(mockVictory.check(any())).thenReturn(Optional.empty());

        gameState.setActivePlayerId(1L);
        gameState.getTurnFlags().setHasAttacked(false);
        attacker.setAttackBlocked(true);

        turnManager.endTurn(gameState);

        assertFalse(attacker.isAttackBlocked());
    }

    @Test
    void testTurnManagerResetsMentalPanicActive() {
        StatusEffectManager mockStatus = mock(StatusEffectManager.class);
        KnockoutService mockKO = mock(KnockoutService.class);
        VictoryConditionChecker mockVictory = mock(VictoryConditionChecker.class);

        TurnManager turnManager = new TurnManager(mockStatus, mockKO, mockVictory);
        when(mockVictory.check(any())).thenReturn(Optional.empty());

        gameState.setActivePlayerId(1L);
        attacker.setMentalPanicActive(true);

        turnManager.endTurn(gameState);

        assertFalse(attacker.isMentalPanicActive());
    }
}
