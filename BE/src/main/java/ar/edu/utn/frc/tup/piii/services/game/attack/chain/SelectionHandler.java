package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class SelectionHandler extends AttackHandler {

    @Override
    public void process(AttackContext context) {
        // TODO: Implement selection logic (e.g., choosing benched targets) when needed
        // For the MVP, we assume the active Pokemon targets the opponent's active Pokemon.
        handleNext(context);
    }
}

