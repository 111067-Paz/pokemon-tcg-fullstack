package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BreakThroughAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Break Through".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState defenderPlayer = context.getDefenderPlayer();
        if (defenderPlayer == null || defenderPlayer.getBench() == null || defenderPlayer.getBench().isEmpty()) {
            return;
        }

        Long targetId = context.getTargetPokemonId();
        if (targetId == null && context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
            targetId = context.getTargetPokemonIds().get(0);
        }

        PokemonInPlay target = null;
        if (targetId != null) {
            final Long tid = targetId;
            target = defenderPlayer.getBench().stream()
                    .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                    .findFirst()
                    .orElse(null);
        }

        // Fallback to the first bench Pokemon if not specified
        if (target == null) {
            target = defenderPlayer.getBench().get(0);
        }

        if (target != null) {
            target.takeDamage(3); // 3 damage counters = 30 damage
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Break Through dealt 30 damage to opponent's bench " + target.getBaseCard().getCardDefinition().getName(), 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
