package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class XBlastAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "X Blast".equalsIgnoreCase(attackName) || "Estallido X".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.setXBlastDisabledTurnsLeft(2); // Will be decremented to 1 at the end of this turn, preventing use next turn.
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    attacker.getBaseCard().getCardDefinition().getName() + " cannot use X Blast next turn.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
