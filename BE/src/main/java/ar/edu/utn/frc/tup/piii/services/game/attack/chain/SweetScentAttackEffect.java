package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SweetScentAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Sweet Scent".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player == null) {
            return;
        }

        // Gather all player's Pokemon in play
        List<PokemonInPlay> allPokemon = new ArrayList<>();
        if (player.getActivePokemon() != null) {
            allPokemon.add(player.getActivePokemon());
        }
        if (player.getBench() != null) {
            allPokemon.addAll(player.getBench());
        }

        Long targetId = context.getTargetPokemonId();
        if (targetId == null && context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
            targetId = context.getTargetPokemonIds().get(0);
        }

        PokemonInPlay target = null;
        if (targetId != null) {
            final Long tid = targetId;
            target = allPokemon.stream()
                    .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                    .findFirst()
                    .orElse(null);
        }

        // Fallback to Active Pokemon if target not found or specified
        if (target == null) {
            target = player.getActivePokemon();
        }

        if (target != null) {
            target.heal(20);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Sweet Scent healed 20 damage from " + target.getBaseCard().getCardDefinition().getName(), 
                    player.getUserId()));
        }
    }
}
