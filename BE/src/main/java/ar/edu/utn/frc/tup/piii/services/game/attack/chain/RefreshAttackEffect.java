package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class RefreshAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Refresh".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.heal(30);
            attacker.getConditions().clear();
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Refresh healed 30 damage and removed all Special Conditions.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
