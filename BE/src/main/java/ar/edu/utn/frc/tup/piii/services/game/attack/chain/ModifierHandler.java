package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class ModifierHandler extends AttackHandler {

    @Override
    public void process(AttackContext context) {
        // TODO: Apply attacker modifiers (tools, abilities) affecting damage output before Weakness/Resistance
        // Pass-through for the MVP
        handleNext(context);
    }
}

