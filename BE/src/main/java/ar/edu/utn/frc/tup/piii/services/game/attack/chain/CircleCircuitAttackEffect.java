package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Raichu's "Circle Circuit" Attack Effect:
 * This attack does 20 damage times the number of your Benched Pokémon.
 */
@Component
public class CircleCircuitAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Circle Circuit".equalsIgnoreCase(attackName) || "Circuito Circular".equalsIgnoreCase(attackName);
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

        PlayerState attacker = context.getAttackerPlayer();
        int benchSize = (attacker != null && attacker.getBench() != null) ? attacker.getBench().size() : 0;
        context.setBaseDamage(benchSize * 20);
    }
}
