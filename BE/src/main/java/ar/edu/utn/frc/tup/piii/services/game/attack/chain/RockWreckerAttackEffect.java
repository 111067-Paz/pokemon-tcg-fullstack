package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class RockWreckerAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Rock Wrecker".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.setAttackBlocked(true);
            context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                    attacker.getBaseCard().getCardDefinition().getName() + " cannot attack during their next turn.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
