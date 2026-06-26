package ar.edu.utn.frc.tup.piii.services.game.status;

import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatusEffectManagerTest {

    @Mock
    private CoinFlipper coinFlipper;

    @InjectMocks
    private StatusEffectManager statusEffectManager;

    private AttackContext attackContext;
    private PokemonInPlay attacker;

    @BeforeEach
    void setUp() {
        attacker = PokemonInPlayTestHelper.make(60, false, "Pikachu", "Lightning");
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        p1.setActivePokemon(attacker);
        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        p2.setActivePokemon(PokemonInPlayTestHelper.make(60, false, "Charmander", "Fire"));

        GameState gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);

        attackContext = new AttackContext(gameState, 1L, "Thunder Shock", 20);
    }

    @Test
    void processPreAttackStatus_shouldBlockAttackIfAsleep() {
        attacker.applyCondition(SpecialCondition.ASLEEP);

        statusEffectManager.processPreAttackStatus(attackContext);

        assertTrue(attackContext.isAttackFailed());
        assertTrue(attackContext.isTurnEnded());
    }

    @Test
    void processPreAttackStatus_shouldBlockAttackIfParalyzed() {
        attacker.applyCondition(SpecialCondition.PARALYZED);

        statusEffectManager.processPreAttackStatus(attackContext);

        assertTrue(attackContext.isAttackFailed());
        assertTrue(attackContext.isTurnEnded());
    }

    @Test
    void processPreAttackStatus_shouldAllowAttackIfConfusedAndHeads() {
        attacker.applyCondition(SpecialCondition.CONFUSED);
        when(coinFlipper.flipCoin()).thenReturn(true);

        statusEffectManager.processPreAttackStatus(attackContext);

        assertFalse(attackContext.isAttackFailed());
        assertFalse(attackContext.isTurnEnded());
        assertEquals(0, attacker.getDamageCounters()); // No self damage
    }

    @Test
    void processPreAttackStatus_shouldFailAttackAndDamageSelfIfConfusedAndTails() {
        attacker.applyCondition(SpecialCondition.CONFUSED);
        when(coinFlipper.flipCoin()).thenReturn(false);

        statusEffectManager.processPreAttackStatus(attackContext);

        assertTrue(attackContext.isAttackFailed());
        assertTrue(attackContext.isTurnEnded());
        assertEquals(3, attacker.getDamageCounters()); // 3 damage counters = 30 dmg
        assertEquals(30, attacker.getCurrentHp()); // 60 - 30 = 30 HP
    }

    @Test
    void processBetweenTurns_shouldApplyPoisonDamage() {
        attacker.applyCondition(SpecialCondition.POISONED);
        statusEffectManager.processBetweenTurns(attacker);
        assertEquals(1, attacker.getDamageCounters());
        assertEquals(50, attacker.getCurrentHp()); // 60 - 10 = 50 HP
        assertTrue(attacker.getConditions().contains(SpecialCondition.POISONED));
    }

    @Test
    void processBetweenTurns_shouldApplyBurnDamageAndPersistIfTails() {
        attacker.applyCondition(SpecialCondition.BURNED);
        when(coinFlipper.flipCoin()).thenReturn(false); // Tails for burn
        statusEffectManager.processBetweenTurns(attacker);
        assertEquals(2, attacker.getDamageCounters());
        assertEquals(40, attacker.getCurrentHp()); // 60 - 20 = 40 HP
        assertTrue(attacker.getConditions().contains(SpecialCondition.BURNED));
    }

    @Test
    void processBetweenTurns_shouldNotApplyBurnDamageAndPersistIfHeads() {
        attacker.applyCondition(SpecialCondition.BURNED);
        when(coinFlipper.flipCoin()).thenReturn(true); // Heads for burn
        statusEffectManager.processBetweenTurns(attacker);
        assertEquals(0, attacker.getDamageCounters());
        assertTrue(attacker.getConditions().contains(SpecialCondition.BURNED));
    }

    @Test
    void processBetweenTurns_shouldKeepAsleepIfTails() {
        attacker.applyCondition(SpecialCondition.ASLEEP);
        when(coinFlipper.flipCoin()).thenReturn(false);
        statusEffectManager.processBetweenTurns(attacker);
        assertTrue(attacker.getConditions().contains(SpecialCondition.ASLEEP));
    }

    @Test
    void processBetweenTurns_shouldWakeUpIfHeads() {
        attacker.applyCondition(SpecialCondition.ASLEEP);
        when(coinFlipper.flipCoin()).thenReturn(true);
        statusEffectManager.processBetweenTurns(attacker);
        assertFalse(attacker.getConditions().contains(SpecialCondition.ASLEEP));
    }

    @Test
    void processBetweenTurns_shouldClearParalyzed() {
        attacker.applyCondition(SpecialCondition.PARALYZED);
        statusEffectManager.processBetweenTurns(attacker);
        assertFalse(attacker.getConditions().contains(SpecialCondition.PARALYZED));
    }

    @Test
    void applyAttackEffect_whenEffectTextIsNull_doesNothing() {
        AttackContext context = contextWithEffectText(null);

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().isEmpty());
    }

    @Test
    void applyAttackEffect_whenEffectTextIsBlank_doesNothing() {
        AttackContext context = contextWithEffectText("   ");

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().isEmpty());
    }

    @Test
    void applyAttackEffect_whenEffectTextMentionsNoKnownCondition_doesNothing() {
        AttackContext context = contextWithEffectText("Discard a Fire Energy attached to this Pokemon.");

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().isEmpty());
    }

    @Test
    void applyAttackEffect_whenTextHasNoCoinFlip_appliesConditionUnconditionally() {
        AttackContext context = contextWithEffectText("The Defending Pokemon is now Poisoned.");

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().contains(SpecialCondition.POISONED));
        verifyNoInteractions(coinFlipper);
    }

    @Test
    void applyAttackEffect_whenTextRequiresCoinFlipAndHeads_appliesCondition() {
        AttackContext context = contextWithEffectText("Flip a coin. If heads, the Defending Pokemon is now Paralyzed.");
        when(coinFlipper.flipCoin()).thenReturn(true);

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().contains(SpecialCondition.PARALYZED));
    }

    @Test
    void applyAttackEffect_whenTextRequiresCoinFlipAndTails_doesNotApplyCondition() {
        AttackContext context = contextWithEffectText("Flip a coin. If heads, the Defending Pokemon is now Asleep.");
        when(coinFlipper.flipCoin()).thenReturn(false);

        statusEffectManager.applyAttackEffect(context);

        assertFalse(context.getActiveDefender().getConditions().contains(SpecialCondition.ASLEEP));
    }

    @Test
    void applyAttackEffect_whenAttackFailed_doesNothingEvenIfTextMentionsCondition() {
        AttackContext context = contextWithEffectText("The Defending Pokemon is now Burned.");
        context.setAttackFailed(true);

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().isEmpty());
        verifyNoInteractions(coinFlipper);
    }

    @Test
    void applyAttackEffect_whenTextMentionsBothActivePokemon_appliesConditionToAttackerToo() {
        AttackContext context = contextWithEffectText("Both Active Pokemon are now Confused.");

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().contains(SpecialCondition.CONFUSED));
        assertTrue(context.getActiveAttacker().getConditions().contains(SpecialCondition.CONFUSED));
    }

    @Test
    void applyAttackEffect_whenTextDoesNotMentionBoth_doesNotApplyConditionToAttacker() {
        AttackContext context = contextWithEffectText("The Defending Pokemon is now Confused.");

        statusEffectManager.applyAttackEffect(context);

        assertTrue(context.getActiveDefender().getConditions().contains(SpecialCondition.CONFUSED));
        assertTrue(context.getActiveAttacker().getConditions().isEmpty());
    }

    @Test
    void applyAttackEffect_whenDefenderIsNull_doesNotThrow() {
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        p1.setActivePokemon(attacker);
        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        // No active Pokemon for the defender

        GameState gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);

        AttackContext context = new AttackContext(gameState, 1L, "Thunder Shock", 20, "The Defending Pokemon is now Confused.");

        assertDoesNotThrow(() -> statusEffectManager.applyAttackEffect(context));
    }

    @Test
    void applyAttackEffect_whenDefenderIsImmune_doesNotApplyCondition() {
        AttackContext context = contextWithEffectText("The Defending Pokemon is now Poisoned.");
        context.getActiveDefender().setImmuneToAttacks(true);

        statusEffectManager.applyAttackEffect(context);

        assertFalse(context.getActiveDefender().getConditions().contains(SpecialCondition.POISONED));
    }

    @Test
    void applyCondition_withoutSlurpuffInPlay_appliesConditionNormally() {
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        player.setBench(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay(UUID.randomUUID(), 60, false, "Clefairy", "Fairy");
        player.setActivePokemon(active);
        
        CardInstance fairyEnergy = new CardInstance(UUID.randomUUID(), 
                ar.edu.utn.frc.tup.piii.dtos.card.CardDTO.builder()
                        .supertype(ar.edu.utn.frc.tup.piii.enums.CardSupertype.ENERGY)
                        .energyType(ar.edu.utn.frc.tup.piii.enums.EnergyType.FAIRY)
                        .build());
        active.getAttachedEnergies().add(fairyEnergy);

        statusEffectManager.applyCondition(player, active, SpecialCondition.POISONED);

        assertTrue(active.getConditions().contains(SpecialCondition.POISONED));
    }

    @Test
    void applyCondition_withSlurpuffInPlayButNoFairyEnergy_appliesConditionNormally() {
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        player.setBench(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay(UUID.randomUUID(), 60, false, "Clefairy", "Fairy");
        player.setActivePokemon(active);
        
        PokemonInPlay slurpuff = new PokemonInPlay(UUID.randomUUID(), 90, false, "Slurpuff", "Fairy");
        player.getBench().add(slurpuff);

        statusEffectManager.applyCondition(player, active, SpecialCondition.POISONED);

        assertTrue(active.getConditions().contains(SpecialCondition.POISONED));
    }

    @Test
    void applyCondition_withSlurpuffInPlayAndFairyEnergy_preventsCondition() {
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        player.setBench(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay(UUID.randomUUID(), 60, false, "Clefairy", "Fairy");
        player.setActivePokemon(active);
        
        CardInstance fairyEnergy = new CardInstance(UUID.randomUUID(), 
                ar.edu.utn.frc.tup.piii.dtos.card.CardDTO.builder()
                        .supertype(ar.edu.utn.frc.tup.piii.enums.CardSupertype.ENERGY)
                        .energyType(ar.edu.utn.frc.tup.piii.enums.EnergyType.FAIRY)
                        .build());
        active.getAttachedEnergies().add(fairyEnergy);

        PokemonInPlay slurpuff = new PokemonInPlay(UUID.randomUUID(), 90, false, "Slurpuff", "Fairy");
        player.getBench().add(slurpuff);

        statusEffectManager.applyCondition(player, active, SpecialCondition.POISONED);

        assertFalse(active.getConditions().contains(SpecialCondition.POISONED));
    }

    private AttackContext contextWithEffectText(String effectText) {
        return new AttackContext(attackContext.getGameState(), 1L, attackContext.getAttackName(), attackContext.getBaseDamage(), effectText);
    }
}
