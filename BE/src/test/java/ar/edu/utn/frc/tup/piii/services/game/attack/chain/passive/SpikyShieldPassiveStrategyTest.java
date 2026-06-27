package ar.edu.utn.frc.tup.piii.services.game.attack.chain.passive;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpikyShieldPassiveStrategyTest {

    private SpikyShieldPassiveStrategy strategy;
    private AttackContext context;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;

    @BeforeEach
    void setUp() {
        strategy = new SpikyShieldPassiveStrategy();
        context = mock(AttackContext.class);
        attacker = mock(PokemonInPlay.class);
        defender = mock(PokemonInPlay.class);

        when(context.getActiveAttacker()).thenReturn(attacker);
        when(context.getActiveDefender()).thenReturn(defender);
    }

    @Test
    void supports_ShouldReturnTrue_ForSpikyShield() {
        assertTrue(strategy.supports("Spiky Shield"));
        assertTrue(strategy.supports("spiky shield"));
    }

    @Test
    void supports_ShouldReturnFalse_ForOtherAbilities() {
        assertFalse(strategy.supports("Fairy Transfer"));
        assertFalse(strategy.supports(null));
    }

    @Test
    void execute_ShouldApply3DamageCounters_WhenDefenderIsDamaged() {
        when(context.isAttackFailed()).thenReturn(false);
        when(context.getCalculatedDamage()).thenReturn(30);

        strategy.execute(context, defender);

        verify(attacker, times(1)).takeDamage(3);
    }

    @Test
    void execute_ShouldNotApplyDamage_WhenOwnerIsNotDefender() {
        PokemonInPlay benched = mock(PokemonInPlay.class);
        
        strategy.execute(context, benched);

        verify(attacker, never()).takeDamage(anyInt());
    }

    @Test
    void execute_ShouldNotApplyDamage_WhenAttackFailed() {
        when(context.isAttackFailed()).thenReturn(true);

        strategy.execute(context, defender);

        verify(attacker, never()).takeDamage(anyInt());
    }

    @Test
    void execute_ShouldNotApplyDamage_WhenDamageIsZero() {
        when(context.isAttackFailed()).thenReturn(false);
        when(context.getCalculatedDamage()).thenReturn(0);

        strategy.execute(context, defender);

        verify(attacker, never()).takeDamage(anyInt());
    }
}
