package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class HealSelfAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Jungle Hammer".equalsIgnoreCase(attackName)
                || "Leech Seed".equalsIgnoreCase(attackName)
                || "Touchdown".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker == null) {
            return;
        }
        String name = context.getAttackName();
        int amount = 0;
        if ("Jungle Hammer".equalsIgnoreCase(name)) {
            amount = 30;
        } else if ("Leech Seed".equalsIgnoreCase(name)) {
            amount = 10;
        } else if ("Touchdown".equalsIgnoreCase(name)) {
            amount = 20;
        }
        attacker.heal(amount);
    }
}
