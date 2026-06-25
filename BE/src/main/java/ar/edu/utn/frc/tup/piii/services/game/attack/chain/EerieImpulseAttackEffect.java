package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Strategy to handle Electrode's "Eerie Impulse" Attack Effect:
 * Flip a coin. If heads, discard an Energy attached to 1 of your opponent's Pokémon.
 */
@Component
@RequiredArgsConstructor
public class EerieImpulseAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Eerie Impulse".equalsIgnoreCase(attackName) || "Onda Anómala".equalsIgnoreCase(attackName);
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

        boolean heads = coinFlipper.flipCoin();
        Long playerId = context.getAttackerPlayer().getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Eerie Impulse: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (heads) {
            PokemonInPlay target = null;
            PokemonInPlay activeDefender = context.getActiveDefender();
            List<PokemonInPlay> defenderBench = context.getDefenderPlayer().getBench();

            Long targetId = null;
            if (context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
                targetId = context.getTargetPokemonIds().get(0);
            } else if (context.getTargetPokemonId() != null) {
                targetId = context.getTargetPokemonId();
            }

            if (targetId != null) {
                if (activeDefender != null && activeDefender.getInPlayId() != null &&
                        ((long) activeDefender.getInPlayId().hashCode() == targetId ||
                         activeDefender.getInPlayId().toString().equalsIgnoreCase(String.valueOf(targetId)))) {
                    target = activeDefender;
                } else if (defenderBench != null) {
                    final Long finalTargetId = targetId;
                    target = defenderBench.stream()
                            .filter(p -> p.getInPlayId() != null &&
                                    ((long) p.getInPlayId().hashCode() == finalTargetId ||
                                     p.getInPlayId().toString().equalsIgnoreCase(String.valueOf(finalTargetId))))
                            .findFirst()
                            .orElse(null);
                }
            }

            // Fallback: target active defender if it has energy, otherwise try bench.
            if (target == null) {
                if (activeDefender != null && activeDefender.getAttachedEnergies() != null && !activeDefender.getAttachedEnergies().isEmpty()) {
                    target = activeDefender;
                } else if (defenderBench != null) {
                    target = defenderBench.stream()
                            .filter(p -> p.getAttachedEnergies() != null && !p.getAttachedEnergies().isEmpty())
                            .findFirst()
                            .orElse(activeDefender);
                }
            }

            if (target != null && target.getAttachedEnergies() != null && !target.getAttachedEnergies().isEmpty()) {
                CardInstance discarded = target.getAttachedEnergies().remove(0);
                context.getDefenderPlayer().getDiscardPile().add(discarded);

                String energyName = discarded.getCardDefinition() != null ? discarded.getCardDefinition().getName() : "Energy";
                context.getEvents().add(new GameEvent("ENERGY_DISCARDED",
                        "Eerie Impulse discarded " + energyName + " from opponent's " + target.getBaseCard().getCardDefinition().getName(),
                        playerId));
            }
        }
    }
}
