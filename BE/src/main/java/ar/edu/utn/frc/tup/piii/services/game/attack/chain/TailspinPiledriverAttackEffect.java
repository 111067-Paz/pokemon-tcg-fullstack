package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class TailspinPiledriverAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Tailspin Piledriver".equalsIgnoreCase(attackName) || "Martinete en Picado".equalsIgnoreCase(attackName);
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
        if (defender != null && defender.getDamageCounters() > 0) {
            context.setBaseDamage(context.getBaseDamage() + 40);
            context.getEvents().add(new GameEvent("EFFECT",
                    "Tailspin Piledriver dealt 40 additional damage because the defender already has damage counters.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
