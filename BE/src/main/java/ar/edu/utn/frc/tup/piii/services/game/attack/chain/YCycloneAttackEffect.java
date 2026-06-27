package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Strategy to handle Yveltal-EX's "Y Cyclone" Attack Effect:
 * Move an Energy from this Pokémon to 1 of your Benched Pokémon.
 */
@Component
public class YCycloneAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Y Cyclone".equalsIgnoreCase(attackName);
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
        PokemonInPlay attacker = context.getActiveAttacker();
        PlayerState player = context.getAttackerPlayer();

        if (attacker == null || attacker.getAttachedEnergies() == null || attacker.getAttachedEnergies().isEmpty() ||
                player == null || player.getBench() == null || player.getBench().isEmpty()) {
            return;
        }

        PokemonInPlay target = null;
        Long targetId = null;
        if (context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
            targetId = context.getTargetPokemonIds().get(0);
        } else if (context.getTargetPokemonId() != null) {
            targetId = context.getTargetPokemonId();
        }

        List<PokemonInPlay> bench = player.getBench();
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

        CardInstance energy = attacker.getAttachedEnergies().remove(0);
        target.getAttachedEnergies().add(energy);

        String energyName = energy.getCardDefinition() != null ? energy.getCardDefinition().getName() : "Energy";
        context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                "Y Cyclone: moved " + energyName + " from Yveltal-EX to benched " + target.getBaseCard().getCardDefinition().getName() + ".",
                player.getUserId()));
    }
}
