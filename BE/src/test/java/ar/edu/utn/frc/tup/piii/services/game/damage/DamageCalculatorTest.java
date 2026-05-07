package ar.edu.utn.frc.tup.piii.services.game.damage;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.model.PokemonInPlay;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DamageCalculatorTest {

    private DamageCalculator damageCalculator;
    private AttackContext attackContext;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;

    @BeforeEach
    void setUp() {
        damageCalculator = new DamageCalculator();

        attacker = new PokemonInPlay(UUID.randomUUID(), 60, false, "Charmander", "Fire");
        defender = new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass");

        PlayerState p1 = new PlayerState(1L, 6);
        p1.setActivePokemon(attacker);

        PlayerState p2 = new PlayerState(2L, 6);
        p2.setActivePokemon(defender);

        GameState gameState = new GameState(1L, p1, p2);
        attackContext = new AttackContext(gameState, 1L, "Ember", 0);
    }

    @Test
    void calculate_shouldApplyNormalDamage() {
        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Scratch", 20);

        damageCalculator.calculate(attackContext);

        assertEquals(20, attackContext.getCalculatedDamage());
        assertEquals(2, defender.getDamageCounters()); // 10 damage = 1 counter
    }

    @Test
    void calculate_shouldApplyWeaknessDamageMultiplier() {
        defender.setWeakness("Fire");
        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Ember", 30);

        damageCalculator.calculate(attackContext);

        // 30 base * 2 weakness = 60
        assertEquals(60, attackContext.getCalculatedDamage());
        assertEquals(6, defender.getDamageCounters());
    }

    @Test
    void calculate_shouldApplyResistanceDamageReduction() {
        defender.setResistance("Fire");
        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Ember", 30);

        damageCalculator.calculate(attackContext);

        // 30 base - 20 resistance = 10
        assertEquals(10, attackContext.getCalculatedDamage());
        assertEquals(1, defender.getDamageCounters());
    }

    @Test
    void calculate_shouldNotAllowNegativeDamage() {
        defender.setResistance("Fire");
        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Ember", 10);

        damageCalculator.calculate(attackContext);

        // 10 base - 20 resistance = -10 -> max(0, -10) = 0
        assertEquals(0, attackContext.getCalculatedDamage());
        assertEquals(0, defender.getDamageCounters());
    }
}


