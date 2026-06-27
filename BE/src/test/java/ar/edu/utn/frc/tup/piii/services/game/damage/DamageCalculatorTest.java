package ar.edu.utn.frc.tup.piii.services.game.damage;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.ModifierHandler;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DamageCalculatorTest {

    private DamageCalculator damageCalculator;
    private ModifierHandler modifierHandler;
    private AttackContext attackContext;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;

    @BeforeEach
    void setUp() {
        modifierHandler = mock(ModifierHandler.class);
        // Default behavior: return damage unmodified
        when(modifierHandler.applyDefenderModifiers(any(), anyInt())).thenAnswer(invocation -> invocation.getArgument(1));

        damageCalculator = new DamageCalculator(modifierHandler);

        attacker = PokemonInPlayTestHelper.make(60, false, "Charmander", "Fire");
        defender = PokemonInPlayTestHelper.make(60, false, "Bulbasaur", "Grass");
        PlayerState p1 = new PlayerState();
        p1.setUserId(1L);
        p1.setActivePokemon(attacker);

        PlayerState p2 = new PlayerState();
        p2.setUserId(2L);
        p2.setActivePokemon(defender);

        GameState gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);
        attackContext = new AttackContext(gameState, 1L, "Ember", 0);
    }

    @Test
    void calculate_shouldDelegateToModifierHandlerForDefenderModifiers() {
        // Stub defender modifiers to subtract 20 damage
        when(modifierHandler.applyDefenderModifiers(any(AttackContext.class), eq(30))).thenReturn(10);

        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Scratch", 30);
        damageCalculator.calculate(attackContext);

        assertEquals(10, attackContext.getCalculatedDamage());
        verify(modifierHandler, times(1)).applyDefenderModifiers(attackContext, 30);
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
    void calculate_shouldUseDynamicWeaknessMultiplier_whenCardDefinesIt() {
        defender.setWeakness("Fire");
        defender.setWeaknessMult(3); // non-default multiplier from the card
        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Ember", 30);

        damageCalculator.calculate(attackContext);

        // 30 base * 3 weakness = 90 (dynamic, not the hardcoded x2)
        assertEquals(90, attackContext.getCalculatedDamage());
        assertEquals(9, defender.getDamageCounters());
    }

    @Test
    void calculate_shouldUseDynamicResistanceValue_whenCardDefinesIt() {
        defender.setResistance("Fire");
        defender.setResistanceValue(-30); // non-default resistance from the card
        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Ember", 50);

        damageCalculator.calculate(attackContext);

        // 50 base - 30 resistance = 20 (dynamic, not the hardcoded -20)
        assertEquals(20, attackContext.getCalculatedDamage());
        assertEquals(2, defender.getDamageCounters());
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

    @Test
    void calculate_shouldApplyMuscleBandBonus() {
        DamageCalculator fallbackCalculator = new DamageCalculator();
        CardDTO toolDef = CardDTO.builder().name("Muscle Band").build();
        attacker.setAttachedTool(new CardInstance(UUID.randomUUID(), toolDef));

        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Scratch", 20);
        fallbackCalculator.calculate(attackContext);

        assertEquals(40, attackContext.getCalculatedDamage());
        assertEquals(4, defender.getDamageCounters());
    }

    @Test
    void calculate_shouldApplyHardCharmReduction() {
        DamageCalculator fallbackCalculator = new DamageCalculator();
        CardDTO toolDef = CardDTO.builder().name("Hard Charm").build();
        defender.setAttachedTool(new CardInstance(UUID.randomUUID(), toolDef));

        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Scratch", 30);
        fallbackCalculator.calculate(attackContext);

        assertEquals(10, attackContext.getCalculatedDamage());
        assertEquals(1, defender.getDamageCounters());
    }

    @Test
    void calculate_shouldBypassWeakness_whenShadowCircleActiveAndDefenderHasDarknessEnergy() {
        GameState state = attackContext.getGameState();
        CardDTO stadiumDef = CardDTO.builder().name("Shadow Circle").build();
        state.setStadiumCard(new CardInstance(UUID.randomUUID(), stadiumDef));

        CardDTO energyDef = CardDTO.builder().name("Darkness Energy").energyType(ar.edu.utn.frc.tup.piii.enums.EnergyType.DARKNESS).build();
        defender.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), energyDef));

        defender.setWeakness("Fire");

        attackContext = new AttackContext(state, 1L, "Ember", 30);
        damageCalculator.calculate(attackContext);

        assertEquals(30, attackContext.getCalculatedDamage());
        assertEquals(3, defender.getDamageCounters());
    }

    @Test
    void calculate_shouldApplyFurCoatReduction() {
        DamageCalculator fallbackCalculator = new DamageCalculator();
        java.util.List<ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO> abilities = new java.util.ArrayList<>();
        abilities.add(ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO.builder().name("Fur Coat").abilityType("Ability").build());
        
        CardDTO defenderCardDef = CardDTO.builder()
                .name("Furfrou")
                .hp(90)
                .abilities(abilities)
                .build();
        
        CardInstance defenderCardInstance = new CardInstance(UUID.randomUUID(), defenderCardDef);
        defender.setBaseCard(defenderCardInstance);
        defender.setCurrentHp(90);
        defender.setDamageCounters(0);

        attackContext = new AttackContext(attackContext.getGameState(), 1L, "Scratch", 40);
        fallbackCalculator.calculate(attackContext);

        // 40 base - 20 Fur Coat = 20
        assertEquals(20, attackContext.getCalculatedDamage());
        assertEquals(2, defender.getDamageCounters());
    }
}
