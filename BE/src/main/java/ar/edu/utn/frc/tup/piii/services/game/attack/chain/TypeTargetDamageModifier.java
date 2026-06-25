package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class TypeTargetDamageModifier implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Leaf Munch".equalsIgnoreCase(attackName);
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

        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null && "GRASS".equalsIgnoreCase(defender.getType())) {
            context.setBaseDamage(context.getBaseDamage() + 20);
        }
    }
}
