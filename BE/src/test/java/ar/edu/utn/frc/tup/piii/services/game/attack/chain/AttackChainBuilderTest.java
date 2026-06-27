package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class AttackChainBuilderTest {

    private AttackChainBuilder attackChainBuilder;

    private EnergyValidationHandler energyValidationHandler;
    private ConfusionCheckHandler confusionCheckHandler;
    private SelectionHandler selectionHandler;
    private PreAttackHandler preAttackHandler;
    private ModifierHandler modifierHandler;
    private DamageCalculationHandler damageCalculationHandler;
    private PostDamageHandler postDamageHandler;
    private KnockoutCheckHandler knockoutCheckHandler;
    private VictoryCheckHandler victoryCheckHandler;
    private EndTurnHandler endTurnHandler;

    @Mock
    private StatusEffectManager statusEffectManager;
    @Mock
    private KnockoutService knockoutService;
    @Mock
    private VictoryConditionChecker victoryConditionChecker;

    @BeforeEach
    void setUp() {
        energyValidationHandler = new EnergyValidationHandler();
        confusionCheckHandler = new ConfusionCheckHandler(null);
        selectionHandler = new SelectionHandler(null);
        preAttackHandler = new PreAttackHandler(new ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService());
        modifierHandler = new ModifierHandler(new java.util.ArrayList<>());
        damageCalculationHandler = new DamageCalculationHandler(null);
        postDamageHandler = new PostDamageHandler(statusEffectManager, Collections.emptyList(), Collections.emptyList());
        knockoutCheckHandler = new KnockoutCheckHandler(null);
        victoryCheckHandler = new VictoryCheckHandler(null);
        endTurnHandler = new EndTurnHandler(new ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager(statusEffectManager, knockoutService, victoryConditionChecker));

        attackChainBuilder = new AttackChainBuilder(
                energyValidationHandler,
                confusionCheckHandler,
                selectionHandler,
                preAttackHandler,
                modifierHandler,
                damageCalculationHandler,
                postDamageHandler,
                knockoutCheckHandler,
                victoryCheckHandler,
                endTurnHandler
        );
    }

    @Test
    void init_shouldBuildChainInExactExpectedOrder() {
        attackChainBuilder.init();

        AttackHandler current = attackChainBuilder.buildChain();

        assertNotNull(current);
        assertEquals(EnergyValidationHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(ConfusionCheckHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(SelectionHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(PreAttackHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(ModifierHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(DamageCalculationHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(PostDamageHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(KnockoutCheckHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(VictoryCheckHandler.class, current.getClass());

        current = current.nextHandler;
        assertEquals(EndTurnHandler.class, current.getClass());

        // Should be the end of the chain
        current = current.nextHandler;
        assertEquals(null, current);
    }
}

