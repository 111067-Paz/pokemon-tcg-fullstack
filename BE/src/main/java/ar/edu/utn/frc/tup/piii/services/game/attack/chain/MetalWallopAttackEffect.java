package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class MetalWallopAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Metal Wallop".equalsIgnoreCase(attackName) || "Golpazo Metálico".equalsIgnoreCase(attackName);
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

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            if (attacker.getMetalWallopTurnsLeft() != null && attacker.getMetalWallopTurnsLeft() > 0) {
                context.setBaseDamage(context.getBaseDamage() + 40);
                context.getEvents().add(new GameEvent("EFFECT",
                        "Metal Wallop dealt 40 additional damage because it was used in the previous turn.",
                        context.getAttackerPlayer().getUserId()));
            }
            attacker.setMetalWallopTurnsLeft(2);
            context.getEvents().add(new GameEvent("EFFECT",
                    attacker.getBaseCard().getCardDefinition().getName() + " will deal 40 more damage with Metal Wallop next turn.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
