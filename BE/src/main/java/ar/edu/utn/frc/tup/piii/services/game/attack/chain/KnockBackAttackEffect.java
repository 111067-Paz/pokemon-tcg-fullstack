package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Strategy to handle Krookodile's "Knock Back" Attack Effect:
 * Your opponent switches their Active Pokémon with 1 of their Benched Pokémon.
 */
@Component
public class KnockBackAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Knock Back".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return false;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState opponent = context.getDefenderPlayer();
        PokemonInPlay currentActive = context.getActiveDefender();

        if (opponent == null || currentActive == null || opponent.getBench() == null || opponent.getBench().isEmpty()) {
            return;
        }

        // Target switches Active with Bench (fallback to first benched if target not selected)
        PokemonInPlay target = null;
        Long targetId = null;
        if (context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
            targetId = context.getTargetPokemonIds().get(0);
        } else if (context.getTargetPokemonId() != null) {
            targetId = context.getTargetPokemonId();
        }

        List<PokemonInPlay> bench = opponent.getBench();
        if (targetId != null) {
            final Long finalTargetId = targetId;
            target = bench.stream()
                    .filter(p -> p.getInPlayId() != null &&
                            ((long) p.getInPlayId().hashCode() == finalTargetId ||
                             p.getInPlayId().toString().equalsIgnoreCase(String.valueOf(finalTargetId))))
                    .findFirst()
                    .orElse(null);
        }

        if (target == null) {
            target = bench.get(0);
        }

        currentActive.setActive(false);
        target.setActive(true);

        opponent.getBench().remove(target);
        opponent.getBench().add(currentActive);
        opponent.setActivePokemon(target);

        context.getEvents().add(new GameEvent("SWITCH_POKEMON",
                "Knock Back: switched opponent's active " + currentActive.getBaseCard().getCardDefinition().getName() + " with " + target.getBaseCard().getCardDefinition().getName(),
                context.getAttackerPlayer().getUserId()));
    }
}
