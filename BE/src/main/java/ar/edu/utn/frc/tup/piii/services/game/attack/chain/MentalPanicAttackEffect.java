package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Malamar's "Mental Panic" Attack Effect:
 * Sets mentalPanicActive on the defender, which forces a coin flip before attacking during their next turn.
 */
@Component
public class MentalPanicAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Mental Panic".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return false;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null) {
            defender.setMentalPanicActive(true);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    defender.getBaseCard().getCardDefinition().getName() + " is affected by Mental Panic.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
