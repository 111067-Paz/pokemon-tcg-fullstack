package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EerieVoiceAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Eerie Voice".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay activeDefender = context.getActiveDefender();
        if (activeDefender != null) {
            activeDefender.takeDamage(2);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Eerie Voice did 20 damage to opponent's Active " + activeDefender.getBaseCard().getCardDefinition().getName(), 
                    context.getAttackerPlayer().getUserId()));
        }

        List<PokemonInPlay> bench = context.getDefenderPlayer().getBench();
        if (bench != null) {
            for (PokemonInPlay benchPk : bench) {
                benchPk.takeDamage(2);
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Eerie Voice did 20 damage to opponent's benched " + benchPk.getBaseCard().getCardDefinition().getName(), 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
