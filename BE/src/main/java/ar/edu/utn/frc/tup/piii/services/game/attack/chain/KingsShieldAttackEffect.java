package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class KingsShieldAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "King's Shield".equalsIgnoreCase(attackName) || "Escudo Real".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.setImmuneToAttacks(true);
            attacker.setKingsShieldDisabledTurnsLeft(2);
            context.getEvents().add(new GameEvent("EFFECT",
                    attacker.getBaseCard().getCardDefinition().getName() + " is now immune to attacks next turn, and cannot use King's Shield next turn.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
