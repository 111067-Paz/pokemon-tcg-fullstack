package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MassageAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Massage".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player == null || player.getBench() == null || player.getBench().isEmpty()) {
            return;
        }

        Long targetId = context.getTargetPokemonId();
        if (targetId == null && context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
            targetId = context.getTargetPokemonIds().get(0);
        }

        PokemonInPlay target = null;
        if (targetId != null) {
            final Long tid = targetId;
            target = player.getBench().stream()
                    .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                    .findFirst()
                    .orElse(null);
        }

        // Fallback to the first damaged bench Pokemon if target is not specified or not found
        if (target == null) {
            target = player.getBench().stream()
                    .filter(p -> p.getDamageCounters() > 0)
                    .findFirst()
                    .orElse(null);
        }

        if (target != null) {
            target.heal(60);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Massage healed 60 damage from " + target.getBaseCard().getCardDefinition().getName(), 
                    player.getUserId()));
        }
    }
}
