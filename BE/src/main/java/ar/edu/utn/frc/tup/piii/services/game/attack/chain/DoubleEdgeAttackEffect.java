package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class DoubleEdgeAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Double-edge".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.takeDamage(1); // 1 damage counter = 10 damage
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    attacker.getBaseCard().getCardDefinition().getName() + " dealt 10 damage to itself.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
