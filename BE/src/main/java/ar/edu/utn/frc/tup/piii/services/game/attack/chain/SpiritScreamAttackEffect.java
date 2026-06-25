package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class SpiritScreamAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Spirit Scream".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        applyToActive(context.getActiveAttacker(), context);
        applyToActive(context.getActiveDefender(), context);
    }

    private void applyToActive(PokemonInPlay pokemon, AttackContext context) {
        if (pokemon != null) {
            int currentHp = pokemon.getCurrentHp();
            if (currentHp > 10) {
                int pointsToLose = currentHp - 10;
                int countersToApply = pointsToLose / 10;
                pokemon.takeDamage(countersToApply);

                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Spirit Scream put " + countersToApply + " damage counters on " + pokemon.getBaseCard().getCardDefinition().getName() + " reducing HP to 10.", 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
