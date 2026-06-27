package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class HocusPinkusAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Hocus Pinkus".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null) {
            defender.setAttackBlocked(true);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    defender.getBaseCard().getCardDefinition().getName() + " cannot attack during opponent's next turn.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
