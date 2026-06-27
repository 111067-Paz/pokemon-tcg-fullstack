package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ModifierHandlerTest {

    private ModifierHandler modifierHandler;
    private AttackContext attackContext;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;

    @BeforeEach
    void setUp() {
        modifierHandler = new ModifierHandler(new ArrayList<>());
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

        attackContext = new AttackContext(gameState, 1L, "Scratch", 20);
    }

    @Test
    void process_shouldCallNextHandler() {
        AttackHandler nextHandler = mock(AttackHandler.class);
        modifierHandler.setNextHandler(nextHandler);

        AttackContext context = mock(AttackContext.class);
        when(context.isTurnEnded()).thenReturn(false);

        modifierHandler.process(context);

        verify(nextHandler, times(1)).process(context);
    }

    @Test
    void applyAttackerModifiers_shouldApplyMuscleBandBonus() {
        CardDTO toolDef = CardDTO.builder().name("Muscle Band").build();
        attacker.setAttachedTool(new CardInstance(UUID.randomUUID(), toolDef));

        modifierHandler.applyAttackerModifiers(attackContext);

        assertEquals(40, attackContext.getBaseDamage());
    }

    @Test
    void applyAttackerModifiers_shouldApplyMoonblastReduction() {
        attacker.setMoonblastEffectActive(true);

        modifierHandler.applyAttackerModifiers(attackContext);

        assertEquals(0, attackContext.getBaseDamage());
    }

    @Test
    void applyDefenderModifiers_shouldApplyHardCharmReduction() {
        CardDTO toolDef = CardDTO.builder().name("Hard Charm").build();
        defender.setAttachedTool(new CardInstance(UUID.randomUUID(), toolDef));

        int finalDamage = modifierHandler.applyDefenderModifiers(attackContext, 30);

        assertEquals(10, finalDamage);
    }

    @Test
    void applyDefenderModifiers_shouldApplyFurCoatReduction() {
        java.util.List<AbilityDTO> abilities = new ArrayList<>();
        abilities.add(AbilityDTO.builder().name("Fur Coat").abilityType("Ability").build());
        
        CardDTO defenderCardDef = CardDTO.builder()
                .name("Furfrou")
                .hp(90)
                .abilities(abilities)
                .build();
        defender.setBaseCard(new CardInstance(UUID.randomUUID(), defenderCardDef));

        int finalDamage = modifierHandler.applyDefenderModifiers(attackContext, 40);

        assertEquals(20, finalDamage);
    }

    @Test
    void applyDefenderModifiers_shouldApplyImmunity() {
        defender.setImmuneToAttacks(true);

        int finalDamage = modifierHandler.applyDefenderModifiers(attackContext, 30);

        assertEquals(0, finalDamage);
    }

    @Test
    void applyDefenderModifiers_shouldApplyHarden() {
        defender.setHardenActive(true);

        // Under or equal to 60 -> 0
        int finalDamage1 = modifierHandler.applyDefenderModifiers(attackContext, 60);
        assertEquals(0, finalDamage1);

        // Above 60 -> unmodified
        int finalDamage2 = modifierHandler.applyDefenderModifiers(attackContext, 70);
        assertEquals(70, finalDamage2);
    }
}
