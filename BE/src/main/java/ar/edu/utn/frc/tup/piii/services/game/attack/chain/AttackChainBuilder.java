package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
@RequiredArgsConstructor
public class AttackChainBuilder {

    private final EnergyValidationHandler energyValidationHandler;
    private final ConfusionCheckHandler confusionCheckHandler;
    private final DamageCalculationHandler damageCalculationHandler;
    private final KnockoutCheckHandler knockoutCheckHandler;
    private final VictoryCheckHandler victoryCheckHandler;
    private final EndTurnHandler endTurnHandler;

    private AttackHandler root;

    @PostConstruct
    public void init() {
        // Construct the chain in the exact order required by the contract
        this.root = energyValidationHandler;
        
        energyValidationHandler.setNextHandler(confusionCheckHandler);
        
        // Stubs for target validation and pre/post attack hooks would go around here 
        // as per contract exact order, but for our working MVP:
        
        confusionCheckHandler.setNextHandler(damageCalculationHandler);
        damageCalculationHandler.setNextHandler(knockoutCheckHandler);
        knockoutCheckHandler.setNextHandler(victoryCheckHandler);
        victoryCheckHandler.setNextHandler(endTurnHandler);
    }

    public AttackHandler buildChain() {
        return this.root;
    }
}

