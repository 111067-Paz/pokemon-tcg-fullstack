package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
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

class ColorlessPokemonAttacksTest {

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

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bibarel").hp(100).pokemonType(EnergyType.COLORLESS).build()), 100, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bidoof").hp(60).pokemonType(EnergyType.COLORLESS).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = Mockito.mock(CoinFlipper.class);
    }

    @Test
    void testDoubleHeadbuttAttackEffect() {
        DoubleHeadbuttAttackEffect strategy = new DoubleHeadbuttAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Double Headbutt"));
        assertTrue(strategy.isPreDamage());

        // 2 heads -> 60 damage
        when(coinFlipper.flipCoin()).thenReturn(true, true);
        AttackContext context = new AttackContext(gameState, 1L, "Double Headbutt", 30);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());

        // 1 heads, 1 tails -> 30 damage
        when(coinFlipper.flipCoin()).thenReturn(true, false);
        context = new AttackContext(gameState, 1L, "Double Headbutt", 30);
        strategy.execute(context);
        assertEquals(30, context.getBaseDamage());

        // 0 heads -> 0 damage
        when(coinFlipper.flipCoin()).thenReturn(false, false);
        context = new AttackContext(gameState, 1L, "Double Headbutt", 30);
        strategy.execute(context);
        assertEquals(0, context.getBaseDamage());
    }

    @Test
    void testHypnoHeadbuttAttackEffect() {
        StatusEffectManager statusEffectManager = new StatusEffectManager(coinFlipper);
        HypnoHeadbuttAttackEffect strategy = new HypnoHeadbuttAttackEffect(statusEffectManager);
        assertTrue(strategy.supports("Hypno Headbutt"));
        assertTrue(strategy.isPreDamage());

        // Without option -> damage stays 60, not asleep
        AttackContext context = new AttackContext(gameState, 1L, "Hypno Headbutt", 60);
        context.setChooseOption(false);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());
        assertFalse(attacker.getConditions().contains(SpecialCondition.ASLEEP));

        // With option -> damage becomes 90, asleep
        context = new AttackContext(gameState, 1L, "Hypno Headbutt", 60);
        context.setChooseOption(true);
        strategy.execute(context);
        assertEquals(90, context.getBaseDamage());
        assertTrue(attacker.getConditions().contains(SpecialCondition.ASLEEP));
    }

    @Test
    void testHyperFangAttackEffect() {
        HyperFangAttackEffect strategy = new HyperFangAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Hyper Fang"));
        assertTrue(strategy.isPreDamage());

        // heads -> stays 40
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Hyper Fang", 40);
        strategy.execute(context);
        assertEquals(40, context.getBaseDamage());

        // tails -> becomes 0
        when(coinFlipper.flipCoin()).thenReturn(false);
        context = new AttackContext(gameState, 1L, "Hyper Fang", 40);
        strategy.execute(context);
        assertEquals(0, context.getBaseDamage());
    }

    @Test
    void testDigAttackEffect() {
        DigAttackEffect strategy = new DigAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Dig"));
        assertFalse(strategy.isPreDamage());

        // heads -> immuneToAttacks
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Dig", 10);
        strategy.execute(context);
        assertTrue(attacker.isImmuneToAttacks());

        // tails -> not immuneToAttacks
        attacker.setImmuneToAttacks(false);
        when(coinFlipper.flipCoin()).thenReturn(false);
        context = new AttackContext(gameState, 1L, "Dig", 10);
        strategy.execute(context);
        assertFalse(attacker.isImmuneToAttacks());
    }

    @Test
    void testEnergySalonAttackEffect() {
        EnergySalonAttackEffect strategy = new EnergySalonAttackEffect();
        assertTrue(strategy.supports("Energy Salon"));
        assertFalse(strategy.isPreDamage());

        CardInstance grass = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.GRASS).supertype(CardSupertype.ENERGY).isBasic(true).build());
        CardInstance fire = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.FIRE).supertype(CardSupertype.ENERGY).isBasic(true).build());
        CardInstance water = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).supertype(CardSupertype.ENERGY).isBasic(true).build());
        CardInstance water2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.WATER).supertype(CardSupertype.ENERGY).isBasic(true).build());

        player1.getDeck().add(grass);
        player1.getDeck().add(fire);
        player1.getDeck().add(water);
        player1.getDeck().add(water2);

        AttackContext context = new AttackContext(gameState, 1L, "Energy Salon", 0);
        strategy.execute(context);

        // Delcatty should retrieve 3 different types: grass, fire, water.
        // Hand should have 3 cards, deck should have 1 card (water2).
        assertEquals(3, player1.getHand().size());
        assertEquals(1, player1.getDeck().size());
        assertTrue(player1.getHand().contains(grass));
        assertTrue(player1.getHand().contains(fire));
        assertTrue(player1.getHand().contains(water));
    }

    @Test
    void testPickupAttackEffect() {
        PickupAttackEffect strategy = new PickupAttackEffect();
        assertTrue(strategy.supports("Pickup"));
        assertFalse(strategy.isPreDamage());

        CardInstance item1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.TRAINER).trainerSubtype(TrainerSubtype.ITEM).name("Ultra Ball").build());
        CardInstance item2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.TRAINER).trainerSubtype(TrainerSubtype.ITEM).name("Switch").build());
        CardInstance supporter = new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.TRAINER).trainerSubtype(TrainerSubtype.SUPPORTER).name("Shauna").build());

        player1.getDiscardPile().add(item1);
        player1.getDiscardPile().add(supporter);
        player1.getDiscardPile().add(item2);

        AttackContext context = new AttackContext(gameState, 1L, "Pickup", 0);
        strategy.execute(context);

        // Diggersby retrieves up to 2 items. Shauna is NOT an Item, so only Ultra Ball and Switch are retrieved.
        assertEquals(2, player1.getHand().size());
        assertEquals(1, player1.getDiscardPile().size());
        assertTrue(player1.getHand().contains(item1));
        assertTrue(player1.getHand().contains(item2));
        assertTrue(player1.getDiscardPile().contains(supporter));
    }

    @Test
    void testRageAttackEffect() {
        RageAttackEffect strategy = new RageAttackEffect();
        assertTrue(strategy.supports("Rage"));
        assertTrue(strategy.isPreDamage());

        attacker.takeDamage(3); // 3 damage counters = 30 damage
        AttackContext context = new AttackContext(gameState, 1L, "Rage", 20);
        strategy.execute(context);

        // 20 + 30 = 50 damage
        assertEquals(50, context.getBaseDamage());
    }

    @Test
    void testEndeavorAttackEffect() {
        EndeavorAttackEffect strategy = new EndeavorAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Endeavor"));
        assertTrue(strategy.isPreDamage());

        when(coinFlipper.flipCoin()).thenReturn(true, false);
        AttackContext context = new AttackContext(gameState, 1L, "Endeavor", 50);
        strategy.execute(context);

        // 50 + 20 = 70 damage
        assertEquals(70, context.getBaseDamage());
    }

    @Test
    void testDoubleHitAttackEffect() {
        DoubleHitAttackEffect strategy = new DoubleHitAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Double Hit"));
        assertTrue(strategy.isPreDamage());

        when(coinFlipper.flipCoin()).thenReturn(true, true);
        AttackContext context = new AttackContext(gameState, 1L, "Double Hit", 30);
        strategy.execute(context);

        assertEquals(60, context.getBaseDamage());
    }

    @Test
    void testSecondBiteAttackEffect() {
        SecondBiteAttackEffect strategy = new SecondBiteAttackEffect();
        assertTrue(strategy.supports("Second Bite"));
        assertTrue(strategy.isPreDamage());

        defender.takeDamage(4); // 4 damage counters = 40 damage
        AttackContext context = new AttackContext(gameState, 1L, "Second Bite", 10);
        strategy.execute(context);

        // 10 + 40 = 50 damage
        assertEquals(50, context.getBaseDamage());
    }

    @Test
    void testMeFirstAttackEffect() {
        MeFirstAttackEffect strategy = new MeFirstAttackEffect();
        assertTrue(strategy.supports("Me First"));
        assertFalse(strategy.isPreDamage());

        CardInstance card = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fletchling").build());
        player1.getDeck().add(card);

        AttackContext context = new AttackContext(gameState, 1L, "Me First", 0);
        strategy.execute(context);

        assertTrue(player1.getDeck().isEmpty());
        assertEquals(1, player1.getHand().size());
        assertEquals(card, player1.getHand().get(0));
    }

    @Test
    void testJumpOnAttackEffect() {
        JumpOnAttackEffect strategy = new JumpOnAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Jump On"));
        assertTrue(strategy.isPreDamage());

        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Jump On", 50);
        strategy.execute(context);

        assertEquals(70, context.getBaseDamage());
    }

    @Test
    void testHealBellAttackEffect() {
        HealBellAttackEffect strategy = new HealBellAttackEffect();
        assertTrue(strategy.supports("Heal Bell"));
        assertFalse(strategy.isPreDamage());

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bidoof").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(benchPk1);

        attacker.takeDamage(2); // 20 damage
        benchPk1.takeDamage(3); // 30 damage

        AttackContext context = new AttackContext(gameState, 1L, "Heal Bell", 0);
        strategy.execute(context);

        // Heals 10 damage from each
        assertEquals(1, attacker.getDamageCounters()); // down to 10 damage
        assertEquals(2, benchPk1.getDamageCounters()); // down to 20 damage
    }

    @Test
    void testBiteOffAttackEffect() {
        BiteOffAttackEffect strategy = new BiteOffAttackEffect();
        assertTrue(strategy.supports("Bite Off"));
        assertTrue(strategy.isPreDamage());

        // Defender not EX
        AttackContext context = new AttackContext(gameState, 1L, "Bite Off", 60);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());

        // Defender is EX
        PokemonInPlay defenderEx = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("M-Blastoise-EX").isEx(true).hp(220).build()), 220, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.setActivePokemon(defenderEx);
        context = new AttackContext(gameState, 1L, "Bite Off", 60);
        strategy.execute(context);
        assertEquals(120, context.getBaseDamage());
    }

    @Test
    void testWildBarkingAttackEffect() {
        WildBarkingAttackEffect strategy = new WildBarkingAttackEffect();
        assertTrue(strategy.supports("Wild Barking"));
        assertFalse(strategy.isPreDamage());

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fletchling").hp(50).build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay benchPk2 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Doduo").hp(70).build()), 70, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(benchPk1);
        player2.getBench().add(benchPk2);

        // Target specified
        AttackContext context = new AttackContext(gameState, 1L, "Wild Barking", 80);
        List<Long> targetIds = new ArrayList<>();
        targetIds.add((long) benchPk2.getInPlayId().hashCode());
        context.setTargetPokemonIds(targetIds);

        strategy.execute(context);
        assertEquals(2, benchPk2.getDamageCounters()); // 20 damage
        assertEquals(0, benchPk1.getDamageCounters());

        // Fallback (no target specified)
        context = new AttackContext(gameState, 1L, "Wild Barking", 80);
        strategy.execute(context);
        assertEquals(2, benchPk1.getDamageCounters()); // benchPk1 is index 0
    }

    @Test
    void testAerialAceAttackEffect() {
        AerialAceAttackEffect strategy = new AerialAceAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Aerial Ace"));
        assertTrue(strategy.isPreDamage());

        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Aerial Ace", 10);
        strategy.execute(context);

        assertEquals(40, context.getBaseDamage());
    }

    @Test
    void testTakeDownAttackEffect() {
        TakeDownAttackEffect strategy = new TakeDownAttackEffect();
        assertTrue(strategy.supports("Take Down"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Take Down", 30);
        strategy.execute(context);

        assertEquals(1, attacker.getDamageCounters()); // 10 self damage
    }

    @Test
    void testSeethingAngerAttackEffect() {
        SeethingAngerAttackEffect strategy = new SeethingAngerAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Seething Anger"));
        assertTrue(strategy.isPreDamage());

        attacker.takeDamage(3); // 3 damage counters
        when(coinFlipper.flipCoin()).thenReturn(true, false, true); // 2 heads

        AttackContext context = new AttackContext(gameState, 1L, "Seething Anger", 30);
        strategy.execute(context);

        assertEquals(60, context.getBaseDamage());
    }

    @Test
    void testAutoStatusConditionFakeOutAndGlare() {
        StatusEffectManager statusEffectManager = new StatusEffectManager(coinFlipper);

        // Fake Out: "Flip a coin. If heads, your opponent's Active Pokémon is now Paralyzed."
        AttackContext context = new AttackContext(gameState, 1L, "Fake Out", 30, "Flip a coin. If heads, your opponent's Active Pokémon is now Paralyzed.");
        when(coinFlipper.flipCoin()).thenReturn(true);
        statusEffectManager.applyAttackEffect(context);
        assertTrue(defender.getConditions().contains(SpecialCondition.PARALYZED));

        // Glare: "Flip a coin. If heads, your opponent's Active Pokémon is now Paralyzed."
        defender.getConditions().clear();
        context = new AttackContext(gameState, 1L, "Glare", 0, "Flip a coin. If heads, your opponent's Active Pokémon is now Paralyzed.");
        when(coinFlipper.flipCoin()).thenReturn(false);
        statusEffectManager.applyAttackEffect(context);
        assertFalse(defender.getConditions().contains(SpecialCondition.PARALYZED));
    }
}
