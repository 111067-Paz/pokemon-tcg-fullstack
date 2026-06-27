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
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import org.mockito.Mockito;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FirePokemonAttacksTest {

    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;

    @BeforeEach
    void setUp() {
        gameState = new GameState();
        player1 = new PlayerState();
        player1.setUserId(1L);
        player1.setHand(new ArrayList<>());
        player1.setDeck(new ArrayDeque<>());
        player1.setDiscardPile(new ArrayList<>());

        player2 = new PlayerState();
        player2.setUserId(2L);
        player2.setHand(new ArrayList<>());
        player2.setDeck(new ArrayDeque<>());
        player2.setDiscardPile(new ArrayList<>());

        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setActivePlayerId(1L);

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Slugma").hp(70).build()), 70, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Charmander").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);
    }

    @Test
    void testBlazeBallAttackEffect() {
        BlazeBallAttackEffect strategy = new BlazeBallAttackEffect();
        assertTrue(strategy.supports("Blaze Ball"));
        assertTrue(strategy.isPreDamage());

        // Attach 2 Fire Energy cards and 1 Grass energy card
        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.FIRE).build()));
        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.FIRE).build()));
        attacker.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().energyType(EnergyType.GRASS).build()));

        AttackContext context = new AttackContext(gameState, 1L, "Blaze Ball", 50);
        strategy.execute(context);

        // 50 + (2 * 20) = 90 damage
        assertEquals(90, context.getBaseDamage());
    }

    @Test
    void testClairvoyantEyeAttackEffect() {
        ClairvoyantEyeAttackEffect strategy = new ClairvoyantEyeAttackEffect();
        assertTrue(strategy.supports("Clairvoyant Eye"));
        assertFalse(strategy.isPreDamage());

        player1.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").build()));
        player1.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fennekin").build()));
        player1.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Braixen").build()));

        AttackContext context = new AttackContext(gameState, 1L, "Clairvoyant Eye", 0);
        strategy.execute(context);

        assertFalse(context.getEvents().isEmpty());
        assertTrue(context.getEvents().get(0).getMessage().contains("Braixen, Fennekin, Fire Energy"));
    }

    @Test
    void testDiscardFireEnergyAttackEffect() {
        DiscardFireEnergyAttackEffect strategy = new DiscardFireEnergyAttackEffect();
        assertTrue(strategy.supports("Fire Tail Slap"));
        assertTrue(strategy.supports("Flamethrower"));
        assertFalse(strategy.isPreDamage());

        // Setup attacker name to Simisear
        attacker.getBaseCard().getCardDefinition().setName("Simisear");

        CardInstance fire = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").energyType(EnergyType.FIRE).build());
        CardInstance grass = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Grass Energy").energyType(EnergyType.GRASS).build());

        attacker.getAttachedEnergies().add(fire);
        attacker.getAttachedEnergies().add(grass);

        AttackContext context = new AttackContext(gameState, 1L, "Flamethrower", 90);
        strategy.execute(context);

        // Simisear should discard fire energy
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(grass, attacker.getAttachedEnergies().get(0));
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals(fire, player1.getDiscardPile().get(0));
    }

    @Test
    void testDiscardAnyEnergyAttackEffect() {
        DiscardAnyEnergyAttackEffect strategy = new DiscardAnyEnergyAttackEffect();
        assertTrue(strategy.supports("Fireworks"));
        assertTrue(strategy.supports("Flamethrower"));

        attacker.getBaseCard().getCardDefinition().setName("Slugma");

        CardInstance fire = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").energyType(EnergyType.FIRE).build());
        CardInstance grass = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Grass Energy").energyType(EnergyType.GRASS).build());

        attacker.getAttachedEnergies().add(grass);
        attacker.getAttachedEnergies().add(fire);

        AttackContext context = new AttackContext(gameState, 1L, "Flamethrower", 50);
        strategy.execute(context);

        // Slugma should discard the first energy (grass)
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(fire, attacker.getAttachedEnergies().get(0));
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals(grass, player1.getDiscardPile().get(0));
    }

    @Test
    void testDiscardAllFireEnergyAttackEffect() {
        DiscardAllFireEnergyAttackEffect strategy = new DiscardAllFireEnergyAttackEffect();
        assertTrue(strategy.supports("Flare Blitz"));

        CardInstance fire1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").energyType(EnergyType.FIRE).build());
        CardInstance fire2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").energyType(EnergyType.FIRE).build());
        CardInstance grass = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Grass Energy").energyType(EnergyType.GRASS).build());

        attacker.getAttachedEnergies().add(fire1);
        attacker.getAttachedEnergies().add(grass);
        attacker.getAttachedEnergies().add(fire2);

        AttackContext context = new AttackContext(gameState, 1L, "Flare Blitz", 100);
        strategy.execute(context);

        // Talonflame should discard all fire energy cards
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(grass, attacker.getAttachedEnergies().get(0));
        assertEquals(2, player1.getDiscardPile().size());
        assertTrue(player1.getDiscardPile().contains(fire1));
        assertTrue(player1.getDiscardPile().contains(fire2));
    }

    @Test
    void testMagmaMantlePreDamageModifier() {
        MagmaMantlePreDamageModifier strategy = new MagmaMantlePreDamageModifier();
        assertTrue(strategy.supports("Magma Mantle"));
        assertTrue(strategy.isPreDamage());

        CardInstance fire = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").energyType(EnergyType.FIRE).build());
        player1.getDeck().push(fire);

        AttackContext context = new AttackContext(gameState, 1L, "Magma Mantle", 30);
        context.setChooseOption(true);
        strategy.execute(context);

        // Top card is Fire Energy, so base damage becomes 30 + 50 = 80
        assertEquals(80, context.getBaseDamage());
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals(fire, player1.getDiscardPile().get(0));

        // If top card is not Fire Energy
        player1.getDeck().clear();
        player1.getDiscardPile().clear();
        CardInstance grass = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Grass Energy").energyType(EnergyType.GRASS).build());
        player1.getDeck().push(grass);

        context = new AttackContext(gameState, 1L, "Magma Mantle", 30);
        context.setChooseOption(true);
        strategy.execute(context);

        assertEquals(30, context.getBaseDamage());
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals(grass, player1.getDiscardPile().get(0));
    }

    @Test
    void testYawnAttackEffect() {
        StatusEffectManager statusEffectManager = new StatusEffectManager(Mockito.mock(CoinFlipper.class));
        YawnAttackEffect strategy = new YawnAttackEffect(statusEffectManager);
        assertTrue(strategy.supports("Yawn"));

        AttackContext context = new AttackContext(gameState, 1L, "Yawn", 0);
        strategy.execute(context);

        assertTrue(defender.getConditions().contains(SpecialCondition.ASLEEP));
    }

    @Test
    void testFlameChargeAttackEffect() {
        FlameChargeAttackEffect strategy = new FlameChargeAttackEffect();
        assertTrue(strategy.supports("Flame Charge"));

        CardInstance fire = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).energyType(EnergyType.FIRE).build());
        CardInstance pk = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fletchling").build());

        player1.getDeck().push(pk);
        player1.getDeck().push(fire);

        AttackContext context = new AttackContext(gameState, 1L, "Flame Charge", 0);
        strategy.execute(context);

        // Fletchinder should search and attach Fire Energy from deck
        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(fire, attacker.getAttachedEnergies().get(0));
        assertEquals(1, player1.getDeck().size());
        assertEquals(pk, player1.getDeck().peek());
    }

    @Test
    void testDevastatingWindAttackEffect() {
        DevastatingWindAttackEffect strategy = new DevastatingWindAttackEffect();
        assertTrue(strategy.supports("Devastating Wind"));

        CardInstance card1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Card 1").build());
        CardInstance card2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Card 2").build());
        player2.getHand().add(card1);
        player2.getHand().add(card2);

        CardInstance deck1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Deck 1").build());
        CardInstance deck2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Deck 2").build());
        CardInstance deck3 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Deck 3").build());
        CardInstance deck4 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Deck 4").build());
        CardInstance deck5 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Deck 5").build());

        player2.getDeck().push(deck1);
        player2.getDeck().push(deck2);
        player2.getDeck().push(deck3);
        player2.getDeck().push(deck4);
        player2.getDeck().push(deck5);

        AttackContext context = new AttackContext(gameState, 1L, "Devastating Wind", 0);
        strategy.execute(context);

        // Opponent (P2) should shuffle hand into deck and draw 4 cards.
        // Total cards in deck + hand = 7. After drawing 4, hand size is 4, deck size is 3.
        assertEquals(4, player2.getHand().size());
        assertEquals(3, player2.getDeck().size());
    }
}
