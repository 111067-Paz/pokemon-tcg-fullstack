package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class PreAttackHandler extends AttackHandler {

    @Override
    public void process(AttackContext context) {
        // TODO: Implement pre-attack requirements (e.g., discard energy to attack)
        // Pass-through for the MVP
        handleNext(context);
    }
}

