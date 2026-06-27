package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class MetalPokemonAttacksTest {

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
        player1.setDiscardPile(new ArrayList<>());
        player1.setBench(new ArrayList<>());

        player2 = new PlayerState();
        player2.setUserId(2L);
        player2.setHand(new ArrayList<>());
        player2.setDiscardPile(new ArrayList<>());
        player2.setBench(new ArrayList<>());

        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setActivePlayerId(1L);

        // Attacker: Skarmory-EX (Metal)
        attacker = PokemonInPlayTestHelper.make(170, true, "Skarmory-EX", "Metal");
        // Defender: Aegislash (Metal)
        defender = PokemonInPlayTestHelper.make(140, false, "Aegislash", "Metal");

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = Mockito.mock(CoinFlipper.class);
        statusEffectManager = new StatusEffectManager(coinFlipper);
    }

    @Test
    void testJoustAttackEffectSupportsAndIsPreDamage() {
        JoustAttackEffect strategy = new JoustAttackEffect();
        assertTrue(strategy.supports("Joust"));
        assertTrue(strategy.supports("Justa"));
        assertTrue(strategy.isPreDamage());
    }

    @Test
    void testJoustAttackEffectDiscardsTool() {
        JoustAttackEffect strategy = new JoustAttackEffect();
        CardInstance tool = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Muscle Band").supertype(CardSupertype.TRAINER).build());
        defender.setAttachedTool(tool);

        AttackContext context = new AttackContext(gameState, 1L, "Joust", 30);
        strategy.execute(context);

        assertNull(defender.getAttachedTool());
        assertEquals(1, player2.getDiscardPile().size());
        assertEquals("Muscle Band", player2.getDiscardPile().get(0).getCardDefinition().getName());
    }

    @Test
    void testTailspinPiledriverAttackEffectBoostsDamage() {
        TailspinPiledriverAttackEffect strategy = new TailspinPiledriverAttackEffect();
        assertTrue(strategy.supports("Tailspin Piledriver"));
        assertTrue(strategy.supports("Martinete en Picado"));
        assertTrue(strategy.isPreDamage());

        // Without damage counters
        AttackContext context1 = new AttackContext(gameState, 1L, "Tailspin Piledriver", 80);
        strategy.execute(context1);
        assertEquals(80, context1.getBaseDamage());

        // With damage counters
        defender.takeDamage(2); // 20 damage
        AttackContext context2 = new AttackContext(gameState, 1L, "Tailspin Piledriver", 80);
        strategy.execute(context2);
        assertEquals(120, context2.getBaseDamage());
    }

    @Test
    void testCutDownAttackEffectCoinFlips() {
        CutDownAttackEffect strategy = new CutDownAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Cut Down"));
        assertTrue(strategy.supports("Recorte"));
        assertFalse(strategy.isPreDamage());

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Metal Energy").supertype(CardSupertype.ENERGY).build());
        defender.getAttachedEnergies().add(energy);

        // Coin flip TAILS -> no discard
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext contextTails = new AttackContext(gameState, 1L, "Cut Down", 0);
        strategy.execute(contextTails);
        assertEquals(1, defender.getAttachedEnergies().size());
        assertEquals(0, player2.getDiscardPile().size());

        // Coin flip HEADS -> discard
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext contextHeads = new AttackContext(gameState, 1L, "Cut Down", 0);
        strategy.execute(contextHeads);
        assertEquals(0, defender.getAttachedEnergies().size());
        assertEquals(1, player2.getDiscardPile().size());
    }

    @Test
    void testMetalSoundAttackEffectConfusesDefender() {
        MetalSoundAttackEffect strategy = new MetalSoundAttackEffect(statusEffectManager);
        assertTrue(strategy.supports("Metal Sound"));
        assertTrue(strategy.supports("Eco Metálico"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Metal Sound", 0);
        strategy.execute(context);

        assertTrue(defender.getConditions().contains(SpecialCondition.CONFUSED));
    }

    @Test
    void testMetalWallopAttackEffectBoostsAndSetsFlags() {
        MetalWallopAttackEffect strategy = new MetalWallopAttackEffect();
        assertTrue(strategy.supports("Metal Wallop"));
        assertTrue(strategy.supports("Golpazo Metálico"));
        assertTrue(strategy.isPreDamage());

        // First use: no boost, sets flag
        AttackContext context1 = new AttackContext(gameState, 1L, "Metal Wallop", 40);
        strategy.execute(context1);
        assertEquals(40, context1.getBaseDamage());
        assertEquals(Integer.valueOf(2), attacker.getMetalWallopTurnsLeft());

        // Second use (while flag is active): boosts damage
        attacker.setMetalWallopTurnsLeft(1);
        AttackContext context2 = new AttackContext(gameState, 1L, "Metal Wallop", 40);
        strategy.execute(context2);
        assertEquals(80, context2.getBaseDamage());
        assertEquals(Integer.valueOf(2), attacker.getMetalWallopTurnsLeft());
    }

    @Test
    void testDualBladesAttackEffectDamageCalc() {
        DualBladesAttackEffect strategy = new DualBladesAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Dual Blades"));
        assertTrue(strategy.supports("Doble Hoja"));
        assertTrue(strategy.isPreDamage());

        // 2 tails -> 0 damage
        when(coinFlipper.flipCoin()).thenReturn(false, false);
        AttackContext context0 = new AttackContext(gameState, 1L, "Dual Blades", 30);
        strategy.execute(context0);
        assertEquals(0, context0.getBaseDamage());

        // 1 head, 1 tail -> 30 damage
        when(coinFlipper.flipCoin()).thenReturn(true, false);
        AttackContext context1 = new AttackContext(gameState, 1L, "Dual Blades", 30);
        strategy.execute(context1);
        assertEquals(30, context1.getBaseDamage());

        // 2 heads -> 60 damage
        when(coinFlipper.flipCoin()).thenReturn(true, true);
        AttackContext context2 = new AttackContext(gameState, 1L, "Dual Blades", 30);
        strategy.execute(context2);
        assertEquals(60, context2.getBaseDamage());
    }

    @Test
    void testKingsShieldAttackEffectAppliesImmunityAndFlag() {
        KingsShieldAttackEffect strategy = new KingsShieldAttackEffect();
        assertTrue(strategy.supports("King's Shield"));
        assertTrue(strategy.supports("Escudo Real"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "King's Shield", 50);
        strategy.execute(context);

        assertTrue(attacker.isImmuneToAttacks());
        assertEquals(Integer.valueOf(2), attacker.getKingsShieldDisabledTurnsLeft());
    }

    @Test
    void testBusterSwingBypassesResistance() {
        DamageCalculator calculator = new DamageCalculator();

        // Setup defender resistance value to Metal type (-20)
        CardDTO defenderDTO = CardDTO.builder()
                .name("Psychic Pokemon")
                .hp(100)
                .supertype(CardSupertype.POKEMON)
                .pokemonType(EnergyType.PSYCHIC)
                .build();
        CardInstance defenderCard = new CardInstance(UUID.randomUUID(), defenderDTO);
        
        PokemonInPlay customDefender = new PokemonInPlay(
                UUID.randomUUID(),
                defenderCard,
                100,
                0,
                new ArrayList<>(),
                null,
                new ArrayList<>(),
                new HashSet<>(),
                0,
                false
        );
        customDefender.setResistance("Metal");
        customDefender.setResistanceValue(-20);

        player2.setActivePokemon(customDefender);

        // Standard attack (like Metal Wallop) should be reduced by 20 (40 -> 20)
        AttackContext contextNormal = new AttackContext(gameState, 1L, "Metal Wallop", 40);
        calculator.calculate(contextNormal);
        assertEquals(20, contextNormal.getCalculatedDamage());

        // Buster Swing attack should bypass resistance, staying at 120 damage
        AttackContext contextBuster = new AttackContext(gameState, 1L, "Buster Swing", 120);
        calculator.calculate(contextBuster);
        assertEquals(120, contextBuster.getCalculatedDamage());
    }
}
