package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class DrainingKissAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Draining Kiss".equalsIgnoreCase(attackName) || "Drain Kiss".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.heal(30);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    attacker.getBaseCard().getCardDefinition().getName() + " healed 30 damage from itself.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
