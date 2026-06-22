package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SelectionHandler extends AttackHandler {

    @Override
    public void process(AttackContext context) {
        if ("Luring Glow".equalsIgnoreCase(context.getAttackName())) {
            performForcedSwitch(context);
        }
        handleNext(context);
    }

    /**
     * Volbeat's "Luring Glow": switches one of the defender's Benched Pokemon
     * with their Active Pokemon, chosen by the attacker.
     */
    private void performForcedSwitch(AttackContext context) {
        PlayerState defender = context.getDefenderPlayer();
        Long targetId = context.getTargetPokemonId();
        PokemonInPlay currentActive = defender.getActivePokemon();

        if (targetId == null || currentActive == null) {
            return;
        }

        Optional<PokemonInPlay> targetOpt = defender.getBench().stream()
                .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == targetId)
                .findFirst();

        if (targetOpt.isEmpty()) {
            return;
        }

        PokemonInPlay target = targetOpt.get();

        currentActive.setActive(false);
        target.setActive(true);

        defender.getBench().remove(target);
        defender.getBench().add(currentActive);
        defender.setActivePokemon(target);
    }
}

