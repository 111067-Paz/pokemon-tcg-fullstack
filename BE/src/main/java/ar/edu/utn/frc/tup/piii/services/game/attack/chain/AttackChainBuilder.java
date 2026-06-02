package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
@RequiredArgsConstructor
public class AttackChainBuilder {

    private final EnergyValidationHandler energyValidationHandler;
    private final ConfusionCheckHandler confusionCheckHandler;
    private final SelectionHandler selectionHandler;
    private final PreAttackHandler preAttackHandler;
    private final ModifierHandler modifierHandler;
    private final DamageCalculationHandler damageCalculationHandler;
    private final PostDamageHandler postDamageHandler;
    private final KnockoutCheckHandler knockoutCheckHandler;
    private final VictoryCheckHandler victoryCheckHandler;
    private final EndTurnHandler endTurnHandler;

    private AttackHandler root;

    @PostConstruct
    public void init() {
        // Construct the chain in the exact order required by the contract
        this.root = energyValidationHandler;

        energyValidationHandler.setNextHandler(confusionCheckHandler);
        confusionCheckHandler.setNextHandler(selectionHandler);
        selectionHandler.setNextHandler(preAttackHandler);
        preAttackHandler.setNextHandler(modifierHandler);
        modifierHandler.setNextHandler(damageCalculationHandler);
        damageCalculationHandler.setNextHandler(postDamageHandler);
        postDamageHandler.setNextHandler(knockoutCheckHandler);
        knockoutCheckHandler.setNextHandler(victoryCheckHandler);
        victoryCheckHandler.setNextHandler(endTurnHandler);
    }

    public AttackHandler buildChain() {
        return this.root;
    }
}
