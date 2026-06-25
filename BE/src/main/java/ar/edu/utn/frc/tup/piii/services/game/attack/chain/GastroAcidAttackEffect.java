package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class GastroAcidAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Gastro Acid".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null) {
            defender.setAbilitiesDisabledTurnCount(2);
            defender.setAbilitiesDisabledSourcePlayerId(context.getAttackerPlayer().getUserId());
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    defender.getBaseCard().getCardDefinition().getName() + "'s Abilities are disabled until the end of your next turn.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
