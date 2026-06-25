package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GrassPokemonAttacksTest {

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
        player2 = new PlayerState();
        player2.setUserId(2L);

        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setActivePlayerId(1L);

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Attacker").hp(100).build()), 100, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Defender").hp(100).build()), 100, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = mock(CoinFlipper.class);
    }

    @Test
    void testHealSelfAttackEffect() {
        HealSelfAttackEffect strategy = new HealSelfAttackEffect();
        assertTrue(strategy.supports("Jungle Hammer"));
        assertTrue(strategy.supports("Leech Seed"));
        assertTrue(strategy.supports("Touchdown"));
        assertFalse(strategy.supports("Scrunch"));

        attacker.takeDamage(5); // 50 damage
        assertEquals(50, attacker.getCurrentHp());

        AttackContext context = new AttackContext(gameState, 1L, "Jungle Hammer", 90);
        strategy.execute(context);

        // heals 30 -> hp becomes 80
        assertEquals(80, attacker.getCurrentHp());
    }

    @Test
    void testHardenAttackEffect() {
        HardenAttackEffect strategy = new HardenAttackEffect();
        assertTrue(strategy.supports("Harden"));

        AttackContext context = new AttackContext(gameState, 1L, "Harden", 0);
        strategy.execute(context);

        assertTrue(attacker.isHardenActive());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testFlashNeedleAttackEffect() {
        FlashNeedleAttackEffect strategy = new FlashNeedleAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Flash Needle"));
        assertTrue(strategy.isPreDamage());

        // heads, tails, heads
        when(coinFlipper.flipCoin()).thenReturn(true, false, true);

        AttackContext context = new AttackContext(gameState, 1L, "Flash Needle", 40);
        strategy.execute(context);

        // 2 heads -> damage is 40 * 2 = 80
        assertEquals(80, context.getBaseDamage());
        assertFalse(attacker.isImmuneToAttacks());

        // 3 heads
        reset(coinFlipper);
        when(coinFlipper.flipCoin()).thenReturn(true, true, true);
        strategy.execute(context);
        assertTrue(attacker.isImmuneToAttacks());
    }

    @Test
    void testPinMissileAttackEffect() {
        PinMissileAttackEffect strategy = new PinMissileAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Pin Missile"));
        assertTrue(strategy.isPreDamage());

        when(coinFlipper.flipCoin()).thenReturn(true, true, false, true); // 3 heads

        AttackContext context = new AttackContext(gameState, 1L, "Pin Missile", 10);
        strategy.execute(context);

        assertEquals(30, context.getBaseDamage());
    }

    @Test
    void testScrunchAttackEffect() {
        ScrunchAttackEffect strategy = new ScrunchAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Scrunch"));

        when(coinFlipper.flipCoin()).thenReturn(true);

        AttackContext context = new AttackContext(gameState, 1L, "Scrunch", 0);
        strategy.execute(context);

        assertTrue(attacker.isImmuneToAttacks());
    }

    @Test
    void testLeadAttackEffectSkiddo() {
        LeadAttackEffect strategy = new LeadAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Lead"));

        // Setup Skiddo
        attacker.getBaseCard().getCardDefinition().setName("Skiddo");

        // Supporter card in deck
        CardInstance supporter = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Professor Sycamore")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.SUPPORTER)
                .build());
        player1.setDeck(new ArrayDeque<>(List.of(supporter)));

        when(coinFlipper.flipCoin()).thenReturn(true);

        AttackContext context = new AttackContext(gameState, 1L, "Lead", 0);
        strategy.execute(context);

        assertTrue(player1.getDeck().isEmpty());
        assertEquals(1, player1.getHand().size());
        assertEquals("Professor Sycamore", player1.getHand().get(0).getCardDefinition().getName());
    }

    @Test
    void testLeadAttackEffectGogoat() {
        LeadAttackEffect strategy = new LeadAttackEffect(coinFlipper);

        attacker.getBaseCard().getCardDefinition().setName("Gogoat");

        CardInstance supporter1 = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Supporter 1")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.SUPPORTER)
                .build());
        CardInstance supporter2 = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Supporter 2")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.SUPPORTER)
                .build());
        player1.setDeck(new ArrayDeque<>(List.of(supporter1, supporter2)));

        // Gogoat does not flip coin, searches 2
        AttackContext context = new AttackContext(gameState, 1L, "Lead", 0);
        strategy.execute(context);

        assertTrue(player1.getDeck().isEmpty());
        assertEquals(2, player1.getHand().size());
    }

    @Test
    void testMachPunchAttackEffect() {
        MachPunchAttackEffect strategy = new MachPunchAttackEffect();
        assertTrue(strategy.supports("Mach Punch"));

        PokemonInPlay benched = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bench").hp(50).build()), 50, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(benched);

        AttackContext context = new AttackContext(gameState, 1L, "Mach Punch", 50);
        strategy.execute(context);

        // bench takes 10 damage -> hp becomes 40
        assertEquals(40, benched.getCurrentHp());
    }

    @Test
    void testPheromotionAttackEffect() {
        PheromotionAttackEffect strategy = new PheromotionAttackEffect();
        assertTrue(strategy.supports("Pheromotion"));

        CardInstance grassPokemon = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Chespin")
                .supertype(CardSupertype.POKEMON)
                .pokemonType(EnergyType.GRASS)
                .build());
        player1.setDeck(new ArrayDeque<>(List.of(grassPokemon)));

        AttackContext context = new AttackContext(gameState, 1L, "Pheromotion", 0);
        strategy.execute(context);

        assertTrue(player1.getDeck().isEmpty());
        assertEquals(1, player1.getHand().size());
        assertEquals("Chespin", player1.getHand().get(0).getCardDefinition().getName());
    }

    @Test
    void testTormentAttackEffect() {
        TormentAttackEffect strategy = new TormentAttackEffect();
        assertTrue(strategy.supports("Torment"));

        AttackContext context = new AttackContext(gameState, 1L, "Torment", 20);
        strategy.execute(context);

        assertEquals(Integer.valueOf(0), defender.getDisabledAttackIndex());
    }

    @Test
    void testTypeTargetDamageModifier() {
        TypeTargetDamageModifier strategy = new TypeTargetDamageModifier();
        assertTrue(strategy.supports("Leaf Munch"));
        assertTrue(strategy.isPreDamage());

        // Defender is Grass
        defender.getBaseCard().getCardDefinition().setPokemonType(EnergyType.GRASS);

        AttackContext context = new AttackContext(gameState, 1L, "Leaf Munch", 10);
        strategy.execute(context);

        assertEquals(30, context.getBaseDamage());
    }

    @Test
    void testQuickAttackDamageModifier() {
        QuickAttackDamageModifier strategy = new QuickAttackDamageModifier(coinFlipper);
        assertTrue(strategy.supports("Quick Attack"));
        assertTrue(strategy.isPreDamage());

        when(coinFlipper.flipCoin()).thenReturn(true);

        AttackContext context = new AttackContext(gameState, 1L, "Quick Attack", 20);
        strategy.execute(context);

        assertEquals(40, context.getBaseDamage());
    }

    @Test
    void testWoodHammerAttackEffect() {
        WoodHammerAttackEffect strategy = new WoodHammerAttackEffect();
        assertTrue(strategy.supports("Wood Hammer"));

        AttackContext context = new AttackContext(gameState, 1L, "Wood Hammer", 70);
        strategy.execute(context);

        assertEquals(1, attacker.getDamageCounters()); // 10 damage to itself
    }

    @Test
    void testChargeDashPreDamageModifier() {
        ChargeDashPreDamageModifier strategy = new ChargeDashPreDamageModifier();
        assertTrue(strategy.supports("Charge Dash"));
        assertTrue(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Charge Dash", 70);
        context.setChooseOption(true);
        strategy.execute(context);

        assertEquals(90, context.getBaseDamage()); // +20 damage

        // If chooseOption is false
        context.setBaseDamage(70);
        context.setChooseOption(false);
        strategy.execute(context);
        assertEquals(70, context.getBaseDamage());
    }

    @Test
    void testChargeDashPostDamageEffect() {
        ChargeDashPostDamageEffect strategy = new ChargeDashPostDamageEffect();
        assertTrue(strategy.supports("Charge Dash"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Charge Dash", 70);
        context.setChooseOption(true);
        strategy.execute(context);

        assertEquals(2, attacker.getDamageCounters()); // 20 damage to itself

        // If chooseOption is false
        attacker.setDamageCounters(0);
        context.setChooseOption(false);
        strategy.execute(context);
        assertEquals(0, attacker.getDamageCounters());
    }

    @Test
    void testTormentAttackEffectWithChosenIndex() {
        TormentAttackEffect strategy = new TormentAttackEffect();
        AttackContext context = new AttackContext(gameState, 1L, "Torment", 20);
        context.setChosenAttackIndex(1); // disables index 1 instead of default 0
        strategy.execute(context);

        assertEquals(Integer.valueOf(1), defender.getDisabledAttackIndex());
    }
}
