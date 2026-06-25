package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class ChargeDashPreDamageModifier implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Charge Dash".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return true;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        if (Boolean.TRUE.equals(context.getChooseOption())) {
            context.setBaseDamage(context.getBaseDamage() + 20);
        }
    }
}
