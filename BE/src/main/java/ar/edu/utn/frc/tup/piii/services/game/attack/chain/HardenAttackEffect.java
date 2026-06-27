package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class HardenAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Harden".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.setHardenActive(true);
        }
    }
}
