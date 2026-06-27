package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.TurnFlags;
import ar.edu.utn.frc.tup.piii.services.game.action.Retreat;
import ar.edu.utn.frc.tup.piii.services.game.action.UseAbility;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnPhaseState;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PsychicPokemonAttacksTest {

    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private CoinFlipper coinFlipper;
    private TurnFlags turnFlags;

    @Mock
    private StatusEffectManager statusEffectManager;
    @Mock
    private KnockoutService knockoutService;
    @Mock
    private VictoryConditionChecker victoryConditionChecker;
    @Mock
    private TurnPhaseState turnPhaseState;
    @Mock
    private MulliganService mulliganService;

    @InjectMocks
    private TurnManager turnManager;

    private RuleValidator ruleValidator;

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
        turnFlags = new TurnFlags();
        gameState.setTurnFlags(turnFlags);
        gameState.setTurnPhase(TurnPhase.MAIN);
        gameState.setFirstTurnOfGame(false);
        gameState.setTurnNumber(2);

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Arbok").hp(90).pokemonType(EnergyType.PSYCHIC).build()), 90, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pumpkaboo").hp(60).pokemonType(EnergyType.PSYCHIC).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = Mockito.mock(CoinFlipper.class);

        // ruleValidator will be instantiated inside tests that need it
    }

    @Test
    void testGastroAcidAttackEffect() {
        GastroAcidAttackEffect strategy = new GastroAcidAttackEffect();
        assertTrue(strategy.supports("Gastro Acid"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Gastro Acid", 20);
        strategy.execute(context);

        assertEquals(2, defender.getAbilitiesDisabledTurnCount());
        assertEquals(1L, defender.getAbilitiesDisabledSourcePlayerId());
        assertTrue(defender.isAbilitiesDisabled());
    }

    @Test
    void testEerieVoiceAttackEffect() {
        EerieVoiceAttackEffect strategy = new EerieVoiceAttackEffect();
        assertTrue(strategy.supports("Eerie Voice"));

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Spoink").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(benchPk1);

        AttackContext context = new AttackContext(gameState, 1L, "Eerie Voice", 0);
        strategy.execute(context);

        assertEquals(2, defender.getDamageCounters());
        assertEquals(40, defender.getCurrentHp());

        assertEquals(2, benchPk1.getDamageCounters());
        assertEquals(40, benchPk1.getCurrentHp());
    }

    @Test
    void testSpiritScreamAttackEffect() {
        SpiritScreamAttackEffect strategy = new SpiritScreamAttackEffect();
        assertTrue(strategy.supports("Spirit Scream"));

        attacker.setCurrentHp(90);
        attacker.setDamageCounters(0);
        defender.setCurrentHp(60);
        defender.setDamageCounters(0);

        AttackContext context = new AttackContext(gameState, 1L, "Spirit Scream", 0);
        strategy.execute(context);

        // Attacker reduced to 10 hp -> 80 damage (8 counters)
        assertEquals(8, attacker.getDamageCounters());
        assertEquals(10, attacker.getCurrentHp());

        // Defender reduced to 10 hp -> 50 damage (5 counters)
        assertEquals(5, defender.getDamageCounters());
        assertEquals(10, defender.getCurrentHp());
    }

    @Test
    void testTrickyStepsAttackEffect() {
        TrickyStepsAttackEffect strategy = new TrickyStepsAttackEffect();
        assertTrue(strategy.supports("Tricky Steps"));

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Psychic Energy").build());
        defender.getAttachedEnergies().add(energy);

        PokemonInPlay benchPk = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Ekans").hp(70).build()), 70, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(benchPk);

        AttackContext context = new AttackContext(gameState, 1L, "Tricky Steps", 30);
        
        // Select benchPk using targetPokemonId
        context.setTargetPokemonId((long) benchPk.getInPlayId().hashCode());

        strategy.execute(context);

        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertEquals(1, benchPk.getAttachedEnergies().size());
        assertEquals(energy, benchPk.getAttachedEnergies().get(0));
    }

    @Test
    void testAstonishAttackEffect() {
        AstonishAttackEffect strategy = new AstonishAttackEffect();
        assertTrue(strategy.supports("Astonish"));

        CardInstance cardInHand = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Spoink").build());
        player2.getHand().add(cardInHand);

        AttackContext context = new AttackContext(gameState, 1L, "Astonish", 0);
        strategy.execute(context);

        assertTrue(player2.getHand().isEmpty());
        assertEquals(1, player2.getDeck().size());
        assertEquals(cardInHand, player2.getDeck().peek());
    }

    @Test
    void testRandomPeckAttackEffect() {
        RandomPeckAttackEffect strategy = new RandomPeckAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Random Peck"));
        assertTrue(strategy.isPreDamage());

        // 2 heads
        when(coinFlipper.flipCoin()).thenReturn(true, true);
        AttackContext context = new AttackContext(gameState, 1L, "Random Peck", 20);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());

        // 1 heads, 1 tails
        when(coinFlipper.flipCoin()).thenReturn(true, false);
        context = new AttackContext(gameState, 1L, "Random Peck", 20);
        strategy.execute(context);
        assertEquals(40, context.getBaseDamage());
    }

    @Test
    void testPoisonRingAttackEffect() {
        PoisonRingAttackEffect strategy = new PoisonRingAttackEffect();
        assertTrue(strategy.supports("Poison Ring"));
        assertFalse(strategy.isPreDamage());

        AttackContext context = new AttackContext(gameState, 1L, "Poison Ring", 70);
        strategy.execute(context);

        assertTrue(defender.isRetreatBlocked());
    }

    @Test
    void testTreeSlamAttackEffect() {
        TreeSlamAttackEffect strategy = new TreeSlamAttackEffect();
        assertTrue(strategy.supports("Tree Slam"));
        assertFalse(strategy.isPreDamage());

        PokemonInPlay benchPk1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Ekans").hp(70).build()), 70, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        PokemonInPlay benchPk2 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Spoink").hp(60).build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(benchPk1);
        player2.getBench().add(benchPk2);

        AttackContext context = new AttackContext(gameState, 1L, "Tree Slam", 60);
        List<Long> targetIds = new ArrayList<>();
        targetIds.add((long) benchPk1.getInPlayId().hashCode());
        targetIds.add((long) benchPk2.getInPlayId().hashCode());
        context.setTargetPokemonIds(targetIds);

        strategy.execute(context);

        assertEquals(2, benchPk1.getDamageCounters());
        assertEquals(50, benchPk1.getCurrentHp());

        assertEquals(2, benchPk2.getDamageCounters());
        assertEquals(40, benchPk2.getCurrentHp());
    }

    @Test
    void testContinuousTumbleAttackEffect() {
        ContinuousTumbleAttackEffect strategy = new ContinuousTumbleAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Continuous Tumble"));
        assertTrue(strategy.isPreDamage());

        // heads, heads, tails
        when(coinFlipper.flipCoin()).thenReturn(true, true, false);
        AttackContext context = new AttackContext(gameState, 1L, "Continuous Tumble", 30);
        strategy.execute(context);
        assertEquals(60, context.getBaseDamage());

        // tails immediately
        when(coinFlipper.flipCoin()).thenReturn(false);
        context = new AttackContext(gameState, 1L, "Continuous Tumble", 30);
        strategy.execute(context);
        assertEquals(0, context.getBaseDamage());
    }

    @Test
    void testRuleValidator_AbilitiesDisabled() {
        TurnManager mockTurnManager = mock(TurnManager.class);
        ruleValidator = new RuleValidator(mockTurnManager, mulliganService, mock(ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver.class));

        when(mockTurnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        attacker.setAbilitiesDisabledTurnCount(2);
        attacker.setAbilitiesDisabledSourcePlayerId(2L);

        List<AbilityDTO> abilities = new ArrayList<>();
        abilities.add(AbilityDTO.builder().name("Forest's Curse").abilityType("Ability").effectText("").build());
        attacker.getBaseCard().getCardDefinition().setAbilities(abilities);

        ValidationResult result = ruleValidator.validateAction(gameState, 1L, new UseAbility((long) attacker.getInPlayId().hashCode(), 0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
        assertEquals("This Pokémon's Abilities are disabled.", result.message());
    }

    @Test
    void testRuleValidator_RetreatBlocked() {
        TurnManager mockTurnManager = mock(TurnManager.class);
        ruleValidator = new RuleValidator(mockTurnManager, mulliganService, mock(ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver.class));

        when(mockTurnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        attacker.setRetreatBlocked(true);

        PokemonInPlay benchPk = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Ekans").hp(70).build()), 70, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(benchPk);

        ValidationResult result = ruleValidator.validateAction(gameState, 1L, new Retreat((long) benchPk.getInPlayId().hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
        assertEquals("Your Active Pokemon cannot retreat due to an effect.", result.message());
    }

    @Test
    void testTurnManager_DecrementsAbilitiesDisabledAndResetsRetreatBlocked() {
        // Setup state for turn change
        attacker.setAbilitiesDisabledTurnCount(2);
        attacker.setAbilitiesDisabledSourcePlayerId(1L); // player1 source of disable
        
        attacker.setRetreatBlocked(true);

        when(victoryConditionChecker.check(any())).thenReturn(Optional.empty());

        // End turn of player 1
        turnManager.endTurn(gameState);

        // Active player switched to player 2.
        // Attacker belongs to player 1 (which was the old active player whose turn ended).
        // Since player 1's turn ended, and player 1 was the source of abilities disable:
        // the abilities disabled turn count on any Pokémon where 1L is the source player ID should be decremented.
        assertEquals(1, attacker.getAbilitiesDisabledTurnCount());
        assertEquals(1L, attacker.getAbilitiesDisabledSourcePlayerId());

        // And since player 1 leaves the active turn, their active Pokemon (attacker) should have retreat blocked reset.
        assertFalse(attacker.isRetreatBlocked());
    }
}
