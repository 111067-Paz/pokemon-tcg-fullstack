package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class RageAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Rage".equalsIgnoreCase(attackName);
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

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            int extraDamage = attacker.getDamageCounters() * 10;
            context.setBaseDamage(context.getBaseDamage() + extraDamage);
        }
    }
}
