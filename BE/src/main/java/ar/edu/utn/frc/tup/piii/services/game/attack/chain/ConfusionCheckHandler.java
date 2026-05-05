package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConfusionCheckHandler extends AttackHandler {
    private final StatusEffectManager statusManager;

    @Override
    public void process(AttackContext context) {
        statusManager.processPreAttackStatus(context);

        if (context.isAttackFailed()) {
            return; // Chain stops here
        }

        handleNext(context);
    }
}

