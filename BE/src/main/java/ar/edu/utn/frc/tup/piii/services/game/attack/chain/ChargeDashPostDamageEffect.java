package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class ChargeDashPostDamageEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Charge Dash".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return false;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        if (Boolean.TRUE.equals(context.getChooseOption())) {
            PokemonInPlay attacker = context.getActiveAttacker();
            if (attacker != null) {
                attacker.takeDamage(2); // 20 damage to itself = 2 damage counters
            }
        }
    }
}
