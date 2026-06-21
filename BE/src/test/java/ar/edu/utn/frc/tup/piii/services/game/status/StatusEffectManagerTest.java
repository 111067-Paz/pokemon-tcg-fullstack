package ar.edu.utn.frc.tup.piii.services.game.status;

import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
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
        attacker = new PokemonInPlay(UUID.randomUUID(), 60, false, "Pikachu", "Lightning");
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        p1.setActivePokemon(attacker);
        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        p2.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Charmander", "Fire"));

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
}
