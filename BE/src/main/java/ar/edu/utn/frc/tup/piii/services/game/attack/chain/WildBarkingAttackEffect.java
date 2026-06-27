package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WildBarkingAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Wild Barking".equalsIgnoreCase(attackName);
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
        PokemonInPlay target = null;

        if (targetIds != null && !targetIds.isEmpty()) {
            Long tid = targetIds.get(0);
            target = bench.stream()
                    .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                    .findFirst()
                    .orElse(null);
        }

        if (target == null) {
            target = bench.get(0);
        }

        target.takeDamage(2);
        context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                "Wild Barking did 20 damage to benched " + target.getBaseCard().getCardDefinition().getName(), 
                context.getAttackerPlayer().getUserId()));
    }
}
