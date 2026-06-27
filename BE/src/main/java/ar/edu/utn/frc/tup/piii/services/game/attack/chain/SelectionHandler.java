package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SelectionHandler extends AttackHandler {

    private final CoinFlipper coinFlipper;

    @Override
    public void process(AttackContext context) {
        ForcedSwitchAttack attack = ForcedSwitchAttack.fromAttackName(context.getAttackName());

        if (attack != null && attack.conditionMet(context, coinFlipper)) {
            if (attack.switchesAttacker()) {
                Long targetId = context.getTargetPokemonId();
                if (targetId == null && context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
                    targetId = context.getTargetPokemonIds().get(0);
                }
                performSwitch(context.getAttackerPlayer(), targetId);
            }
            if (attack.switchesDefender()) {
                Long defenderTargetId = null;
                if (attack.isDefenderTargetChosenByAttacker()) {
                    defenderTargetId = context.getTargetPokemonId();
                    if (defenderTargetId == null && context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
                        defenderTargetId = context.getTargetPokemonIds().get(0);
                    }
                } else if (context.getTargetPokemonIds() != null && context.getTargetPokemonIds().size() > 1) {
                    defenderTargetId = context.getTargetPokemonIds().get(1);
                }
                performSwitch(context.getDefenderPlayer(), defenderTargetId);
            }
        }

        handleNext(context);
    }

    /**
     * Switches the given player's Active Pokemon with one of their Benched Pokemon.
     */
    private void performSwitch(PlayerState player, Long targetId) {
        PokemonInPlay currentActive = player.getActivePokemon();
        if (currentActive == null || player.getBench().isEmpty()) {
            return;
        }

        PokemonInPlay target = resolveTarget(player, targetId);
        if (target == null) {
            return;
        }

        currentActive.setActive(false);
        target.setActive(true);

        player.getBench().remove(target);
        player.getBench().add(currentActive);
        player.setActivePokemon(target);
    }

    private PokemonInPlay resolveTarget(PlayerState player, Long targetId) {
        if (targetId == null) {
            return player.getBench().get(0);
        }

        Optional<PokemonInPlay> targetOpt = player.getBench().stream()
                .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == targetId)
                .findFirst();

        return targetOpt.orElse(null);
    }
}
