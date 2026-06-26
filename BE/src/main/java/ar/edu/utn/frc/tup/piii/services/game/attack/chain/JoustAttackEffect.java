package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class JoustAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Joust".equalsIgnoreCase(attackName) || "Justa".equalsIgnoreCase(attackName);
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
        if (defender != null && defender.getAttachedTool() != null) {
            CardInstance tool = defender.getAttachedTool();
            defender.setAttachedTool(null);
            if (context.getDefenderPlayer() != null && context.getDefenderPlayer().getDiscardPile() != null) {
                context.getDefenderPlayer().getDiscardPile().add(tool);
            }
            context.getEvents().add(new GameEvent("DISCARD",
                    "Discarded " + tool.getCardDefinition().getName() + " attached to " + defender.getBaseCard().getCardDefinition().getName(),
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
