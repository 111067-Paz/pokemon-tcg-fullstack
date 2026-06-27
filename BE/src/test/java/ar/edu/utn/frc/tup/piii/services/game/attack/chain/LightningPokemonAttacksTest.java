package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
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

class LightningPokemonAttacksTest {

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

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").hp(60).pokemonType(EnergyType.LIGHTNING).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Voltorb").hp(50).pokemonType(EnergyType.LIGHTNING).build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = Mockito.mock(CoinFlipper.class);
    }

    @Test
    void testQuickAttackDamageModifier() {
        QuickAttackDamageModifier strategy = new QuickAttackDamageModifier(coinFlipper);
        assertTrue(strategy.supports("Quick Attack"));
        assertTrue(strategy.supports("Water Splash"));
        assertTrue(strategy.isPreDamage());

        // Heads with effectText specifying "10 more damage" (Pikachu)
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Quick Attack", 20, "Flip a coin. If heads, this attack does 10 more damage.");
        strategy.execute(context);
        assertEquals(30, context.getBaseDamage());

        // Heads with effectText specifying "20 more damage" (Panpour/Water Splash)
        when(coinFlipper.flipCoin()).thenReturn(true);
        context = new AttackContext(gameState, 1L, "Water Splash", 10, "Flip a coin. If heads, this attack does 20 more damage.");
        strategy.execute(context);
        assertEquals(30, context.getBaseDamage());

        // Heads with null effectText (backward-compatible fallback to 20)
        when(coinFlipper.flipCoin()).thenReturn(true);
        context = new AttackContext(gameState, 1L, "Quick Attack", 20, null);
        strategy.execute(context);
        assertEquals(40, context.getBaseDamage());

        // Tails -> no extra damage
        when(coinFlipper.flipCoin()).thenReturn(false);
        context = new AttackContext(gameState, 1L, "Quick Attack", 20, "Flip a coin. If heads, this attack does 10 more damage.");
        strategy.execute(context);
        assertEquals(20, context.getBaseDamage());
    }

    @Test
    void testCircleCircuitAttackEffect() {
        CircleCircuitAttackEffect strategy = new CircleCircuitAttackEffect();
        assertTrue(strategy.supports("Circle Circuit"));
        assertTrue(strategy.isPreDamage());

        // 0 benched Pokemon
        AttackContext context = new AttackContext(gameState, 1L, "Circle Circuit", 0);
        strategy.execute(context);
        assertEquals(0, context.getBaseDamage());

        // Add 3 benched Pokemon
        PokemonInPlay bench1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Voltorb").build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay bench2 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Electrode").build()), 90, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay bench3 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Emolga-EX").build()), 110, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(bench1);
        player1.getBench().add(bench2);
        player1.getBench().add(bench3);

        context = new AttackContext(gameState, 1L, "Circle Circuit", 0);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());
    }

    @Test
    void testEerieImpulseAttackEffect() {
        EerieImpulseAttackEffect strategy = new EerieImpulseAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Eerie Impulse"));
        assertFalse(strategy.isPreDamage());

        // Mock tails -> no discard
        when(coinFlipper.flipCoin()).thenReturn(false);
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Lightning Energy").energyType(EnergyType.LIGHTNING).supertype(CardSupertype.ENERGY).build());
        defender.getAttachedEnergies().add(energy);

        AttackContext context = new AttackContext(gameState, 1L, "Eerie Impulse", 0);
        strategy.execute(context);
        assertEquals(1, defender.getAttachedEnergies().size());
        assertTrue(player2.getDiscardPile().isEmpty());

        // Mock heads -> active defender energy discarded
        when(coinFlipper.flipCoin()).thenReturn(true);
        context = new AttackContext(gameState, 1L, "Eerie Impulse", 0);
        strategy.execute(context);
        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertEquals(1, player2.getDiscardPile().size());
        assertEquals(energy, player2.getDiscardPile().get(0));

        // Test Eerie Impulse targeting benched Pokemon
        PokemonInPlay benchedDefender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Voltorb").build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        CardInstance benchedEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Lightning Energy").energyType(EnergyType.LIGHTNING).supertype(CardSupertype.ENERGY).build());
        benchedDefender.getAttachedEnergies().add(benchedEnergy);
        player2.getBench().add(benchedDefender);

        // Target by hashcode
        when(coinFlipper.flipCoin()).thenReturn(true);
        context = new AttackContext(gameState, 1L, "Eerie Impulse", 0);
        context.setTargetPokemonId((long) benchedDefender.getInPlayId().hashCode());
        strategy.execute(context);
        assertTrue(benchedDefender.getAttachedEnergies().isEmpty());
        assertEquals(2, player2.getDiscardPile().size());
        assertEquals(benchedEnergy, player2.getDiscardPile().get(1));
    }

    @Test
    void testEnergyGlideAttackEffect() {
        EnergyGlideAttackEffect strategy = new EnergyGlideAttackEffect();
        assertTrue(strategy.supports("Energy Glide"));
        assertFalse(strategy.isPreDamage());

        // Deck has no Lightning Energy -> no attach, no switch
        CardInstance fireEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").energyType(EnergyType.FIRE).supertype(CardSupertype.ENERGY).build());
        player1.getDeck().add(fireEnergy);
        PokemonInPlay benchedAttacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Voltorb").build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(benchedAttacker);

        AttackContext context = new AttackContext(gameState, 1L, "Energy Glide", 0);
        strategy.execute(context);
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertSame(attacker, player1.getActivePokemon());

        // Add Lightning Energy to deck -> attaches, shuffles, switches
        CardInstance lightningEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Lightning Energy").energyType(EnergyType.LIGHTNING).supertype(CardSupertype.ENERGY).build());
        player1.getDeck().add(lightningEnergy);
        context = new AttackContext(gameState, 1L, "Energy Glide", 0);
        strategy.execute(context);

        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(lightningEnergy, attacker.getAttachedEnergies().get(0));
        assertSame(benchedAttacker, player1.getActivePokemon());
        assertFalse(player1.getDeck().contains(lightningEnergy));
    }

    @Test
    void testElectronCrushAttackEffect() {
        ElectronCrushAttackEffect strategy = new ElectronCrushAttackEffect();
        assertTrue(strategy.supports("Electron Crush"));
        assertTrue(strategy.isPreDamage());

        // Option false -> no change
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Lightning Energy").energyType(EnergyType.LIGHTNING).supertype(CardSupertype.ENERGY).build());
        attacker.getAttachedEnergies().add(energy);

        AttackContext context = new AttackContext(gameState, 1L, "Electron Crush", 60);
        context.setChooseOption(false);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());
        assertEquals(1, attacker.getAttachedEnergies().size());

        // Option true but no energy -> no change
        attacker.getAttachedEnergies().clear();
        context = new AttackContext(gameState, 1L, "Electron Crush", 60);
        context.setChooseOption(true);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());

        // Option true with energy -> base damage increases by 30, energy discarded
        attacker.getAttachedEnergies().add(energy);
        context = new AttackContext(gameState, 1L, "Electron Crush", 60);
        context.setChooseOption(true);
        strategy.execute(context);
        assertEquals(90, context.getBaseDamage());
        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals(energy, player1.getDiscardPile().get(0));
    }
}
