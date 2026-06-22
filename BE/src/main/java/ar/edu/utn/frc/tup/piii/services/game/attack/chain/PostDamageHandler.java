package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PostDamageHandler extends AttackHandler {

    private final StatusEffectManager statusEffectManager;

    @Override
    public void process(AttackContext context) {
        statusEffectManager.applyAttackEffect(context);
        handleNext(context);
    }
}

