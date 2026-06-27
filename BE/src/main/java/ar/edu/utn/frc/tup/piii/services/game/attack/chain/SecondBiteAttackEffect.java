package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class SecondBiteAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Second Bite".equalsIgnoreCase(attackName);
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
        if (defender != null) {
            int extraDamage = defender.getDamageCounters() * 10;
            context.setBaseDamage(context.getBaseDamage() + extraDamage);
        }
    }
}
