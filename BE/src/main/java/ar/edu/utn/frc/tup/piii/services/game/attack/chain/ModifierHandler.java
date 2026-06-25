package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ModifierHandler extends AttackHandler {

    private final List<AttackEffectStrategy> strategies;

    public ModifierHandler() {
        this.strategies = new java.util.ArrayList<>();
    }

    @Autowired
    public ModifierHandler(List<AttackEffectStrategy> strategies) {
        this.strategies = strategies;
    }

    @Override
    public void process(AttackContext context) {
        if (strategies != null) {
            for (AttackEffectStrategy strategy : strategies) {
                if (strategy.supports(context.getAttackName()) && strategy.isPreDamage()) {
                    strategy.execute(context);
                }
            }
        }
        handleNext(context);
    }
}

