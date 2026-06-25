package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class MachPunchAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Mach Punch".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState defender = context.getDefenderPlayer();
        if (defender == null || defender.getBench().isEmpty()) {
            return;
        }

        PokemonInPlay target = null;
        if (context.getTargetPokemonId() != null) {
            String targetIdStr = String.valueOf(context.getTargetPokemonId());
            target = defender.getBench().stream()
                    .filter(p -> p.getInPlayId() != null && p.getInPlayId().toString().equalsIgnoreCase(targetIdStr))
                    .findFirst()
                    .orElse(null);
        }

        // Fallback to first benched Pokemon if target selection not found/specified
        if (target == null && !defender.getBench().isEmpty()) {
            target = defender.getBench().get(0);
        }

        if (target != null) {
            target.takeDamage(1); // 10 damage = 1 damage counter
        }
    }
}
