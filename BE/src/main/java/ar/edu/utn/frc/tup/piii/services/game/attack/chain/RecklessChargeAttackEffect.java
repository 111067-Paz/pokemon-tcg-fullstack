package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class RecklessChargeAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Reckless Charge".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.takeDamage(1); // 10 damage = 1 damage counter
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Reckless Charge did 10 damage to self.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
