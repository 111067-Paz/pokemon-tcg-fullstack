package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class EnergyValidationHandler extends AttackHandler {
    @Override
    public void process(AttackContext context) {
        // Stub: Energy validation MVP logic goes here.
        // For MVP, we assume the AttackAction request already validated base costs
        // via RuleValidator before reaching the GameEngine. 
        
        handleNext(context);
    }
}

