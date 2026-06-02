package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class PostDamageHandler extends AttackHandler {

    @Override
    public void process(AttackContext context) {
        // TODO: Apply secondary effects of the attack after damage (e.g., heal attacker, apply status to defender)
        // Pass-through for the MVP
        handleNext(context);
    }
}

