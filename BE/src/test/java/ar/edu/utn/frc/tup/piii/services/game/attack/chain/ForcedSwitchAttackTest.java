package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForcedSwitchAttackTest {

    @Test
    void testLuringGlow() {
        ForcedSwitchAttack attack = ForcedSwitchAttack.LURING_GLOW;
        assertFalse(attack.switchesAttacker());
        assertTrue(attack.switchesDefender());
        assertTrue(attack.isDefenderTargetChosenByAttacker());
        assertTrue(attack.conditionMet(null, null));
    }

    @Test
    void testKnockBack() {
        ForcedSwitchAttack attack = ForcedSwitchAttack.KNOCK_BACK;
        assertFalse(attack.switchesAttacker());
        assertTrue(attack.switchesDefender());
        assertFalse(attack.isDefenderTargetChosenByAttacker());
        assertTrue(attack.conditionMet(null, null));
    }

    @Test
    void testRapidSpin() {
        ForcedSwitchAttack attack = ForcedSwitchAttack.RAPID_SPIN;
        assertTrue(attack.switchesAttacker());
        assertTrue(attack.switchesDefender());
        assertFalse(attack.isDefenderTargetChosenByAttacker());
        assertTrue(attack.conditionMet(null, null));
    }

    @Test
    void testBounce() {
        ForcedSwitchAttack attack = ForcedSwitchAttack.BOUNCE;
        assertTrue(attack.switchesAttacker());
        assertFalse(attack.switchesDefender());
        assertFalse(attack.isDefenderTargetChosenByAttacker());

        CoinFlipper coinFlipper = mock(CoinFlipper.class);
        when(coinFlipper.flipCoin()).thenReturn(true);
        assertTrue(attack.conditionMet(null, coinFlipper));

        when(coinFlipper.flipCoin()).thenReturn(false);
        assertFalse(attack.conditionMet(null, coinFlipper));
    }

    @Test
    void testEnergyGlide() {
        ForcedSwitchAttack attack = ForcedSwitchAttack.ENERGY_GLIDE;
        assertTrue(attack.switchesAttacker());
        assertFalse(attack.switchesDefender());
        assertFalse(attack.isDefenderTargetChosenByAttacker());

        AttackContext context = mock(AttackContext.class);
        GameState gameState = mock(GameState.class);
        ar.edu.utn.frc.tup.piii.services.game.TurnFlags flags = new ar.edu.utn.frc.tup.piii.services.game.TurnFlags();
        
        when(context.getGameState()).thenReturn(gameState);
        when(gameState.getTurnFlags()).thenReturn(flags);

        flags.setHasAttachedEnergy(true);
        assertTrue(attack.conditionMet(context, null));

        flags.setHasAttachedEnergy(false);
        assertFalse(attack.conditionMet(context, null));
    }

    @Test
    void fromAttackName_shouldReturnCorrectEnum() {
        assertEquals(ForcedSwitchAttack.LURING_GLOW, ForcedSwitchAttack.fromAttackName("Luring Glow"));
        assertEquals(ForcedSwitchAttack.LURING_GLOW, ForcedSwitchAttack.fromAttackName("LURING GLOW")); // Case insensitive
        assertEquals(ForcedSwitchAttack.KNOCK_BACK, ForcedSwitchAttack.fromAttackName("Knock Back"));
        assertEquals(ForcedSwitchAttack.RAPID_SPIN, ForcedSwitchAttack.fromAttackName("Rapid Spin"));
        assertEquals(ForcedSwitchAttack.BOUNCE, ForcedSwitchAttack.fromAttackName("Bounce"));
        assertEquals(ForcedSwitchAttack.ENERGY_GLIDE, ForcedSwitchAttack.fromAttackName("Energy Glide"));
    }

    @Test
    void fromAttackName_shouldReturnNullForInvalidName() {
        assertNull(ForcedSwitchAttack.fromAttackName("Invalid Attack"));
        assertNull(ForcedSwitchAttack.fromAttackName(null));
        assertNull(ForcedSwitchAttack.fromAttackName(""));
    }
}
