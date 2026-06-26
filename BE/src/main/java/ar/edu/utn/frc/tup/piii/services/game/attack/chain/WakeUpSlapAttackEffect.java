package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class WakeUpSlapAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Wake-Up Slap".equalsIgnoreCase(attackName);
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
        if (defender != null && defender.getConditions() != null && !defender.getConditions().isEmpty()) {
            context.setBaseDamage(context.getBaseDamage() + 60);
            defender.getConditions().clear();
            context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                    "Wake-Up Slap deals 60 more damage and removes all special conditions from defending Pokémon.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
