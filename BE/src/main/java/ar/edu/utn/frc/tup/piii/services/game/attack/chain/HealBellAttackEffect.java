package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class HealBellAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Heal Bell".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player != null) {
            int healedCount = 0;

            PokemonInPlay active = player.getActivePokemon();
            if (active != null && active.getDamageCounters() > 0) {
                active.heal(10);
                healedCount++;
            }

            if (player.getBench() != null) {
                for (PokemonInPlay benchPk : player.getBench()) {
                    if (benchPk.getDamageCounters() > 0) {
                        benchPk.heal(10);
                        healedCount++;
                    }
                }
            }

            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Heal Bell healed 10 damage from " + healedCount + " Pokémon.", 
                    player.getUserId()));
        }
    }
}
