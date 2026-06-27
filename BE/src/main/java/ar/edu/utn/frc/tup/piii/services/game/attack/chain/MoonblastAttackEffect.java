package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class MoonblastAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Moonblast".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null) {
            defender.setMoonblastEffectActive(true);
            context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                    defender.getBaseCard().getCardDefinition().getName() + "'s attacks will deal 20 less damage next turn.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
