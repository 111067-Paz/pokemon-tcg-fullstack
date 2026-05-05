package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class EndTurnHandler extends AttackHandler {

    @Override
    public void process(AttackContext context) {
        // Automatically end turn after attacking, per rules contract
        context.setTurnEnded(true);
        handleNext(context);
    }
}

