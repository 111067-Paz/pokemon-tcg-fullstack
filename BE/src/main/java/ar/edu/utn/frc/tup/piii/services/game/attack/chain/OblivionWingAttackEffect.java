package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Strategy to handle Yveltal's "Oblivion Wing" Attack Effect:
 * Attach 1 Darkness Energy card from your discard pile to 1 of your Benched Pokémon.
 */
@Component
public class OblivionWingAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Oblivion Wing".equalsIgnoreCase(attackName);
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
        PlayerState player = context.getAttackerPlayer();
        if (player == null || player.getDiscardPile() == null || player.getBench() == null || player.getBench().isEmpty()) {
            return;
        }

        CardInstance darkEnergy = null;
        for (CardInstance ci : player.getDiscardPile()) {
            if (ci.getCardDefinition() != null &&
                    ci.getCardDefinition().getSupertype() == CardSupertype.ENERGY &&
                    ci.getCardDefinition().getEnergyType() == EnergyType.DARKNESS) {
                darkEnergy = ci;
                break;
            }
        }

        if (darkEnergy != null) {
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

            player.getDiscardPile().remove(darkEnergy);
            target.getAttachedEnergies().add(darkEnergy);

            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    "Oblivion Wing: attached 1 Darkness Energy from discard pile to " + target.getBaseCard().getCardDefinition().getName() + ".",
                    player.getUserId()));
        }
    }
}
