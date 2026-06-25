package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class HydroBombardAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Hydro Bombard".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        List<PokemonInPlay> bench = context.getDefenderPlayer().getBench();
        if (bench == null || bench.isEmpty()) {
            return;
        }

        List<Long> targetIds = context.getTargetPokemonIds();
        List<PokemonInPlay> targets = new ArrayList<>();

        if (targetIds != null && !targetIds.isEmpty()) {
            for (Long tid : targetIds) {
                PokemonInPlay found = bench.stream()
                        .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                        .findFirst()
                        .orElse(null);
                if (found != null && !targets.contains(found)) {
                    targets.add(found);
                }
            }
        }

        // Fallback: if we don't have enough targets, add the first available ones
        int requiredCount = Math.min(2, bench.size());
        for (PokemonInPlay p : bench) {
            if (targets.size() >= requiredCount) {
                break;
            }
            if (!targets.contains(p)) {
                targets.add(p);
            }
        }

        // Apply 30 damage (3 counters) to the selected benched Pokemon
        for (PokemonInPlay target : targets) {
            target.takeDamage(3);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Hydro Bombard did 30 damage to benched " + target.getBaseCard().getCardDefinition().getName(), 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
