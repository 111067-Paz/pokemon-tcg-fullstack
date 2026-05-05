package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DamageCalculationHandler extends AttackHandler {
    private final DamageCalculator damageCalculator;

    @Override
    public void process(AttackContext context) {
        damageCalculator.calculate(context);
        handleNext(context);
    }
}

