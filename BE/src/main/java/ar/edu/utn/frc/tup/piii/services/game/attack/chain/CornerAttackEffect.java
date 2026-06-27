package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Zoroark's "Corner" Attack Effect:
 * The Defending Pokémon can't retreat during your opponent's next turn.
 */
@Component
public class CornerAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Corner".equalsIgnoreCase(attackName);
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
            defender.setRetreatBlocked(true);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    defender.getBaseCard().getCardDefinition().getName() + " cannot retreat during the opponent's next turn.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
