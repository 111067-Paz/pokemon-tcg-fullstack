package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Strategy to handle Zoroark's "Night Claw" Attack Effect:
 * Flip a coin. If tails, discard 2 Energies attached to this Pokémon.
 */
@Component
@RequiredArgsConstructor
public class NightClawAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Night Claw".equalsIgnoreCase(attackName);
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
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Night Claw: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (!heads) {
            PokemonInPlay attacker = context.getActiveAttacker();
            PlayerState player = context.getAttackerPlayer();
            if (attacker != null && attacker.getAttachedEnergies() != null) {
                List<CardInstance> energies = attacker.getAttachedEnergies();
                int toRemove = Math.min(2, energies.size());
                List<CardInstance> removed = new ArrayList<>();
                for (int i = 0; i < toRemove; i++) {
                    removed.add(energies.remove(0));
                }
                if (player != null && player.getDiscardPile() != null) {
                    player.getDiscardPile().addAll(removed);
                }
                context.getEvents().add(new GameEvent("ENERGY_DISCARDED",
                        "Night Claw: discarded " + removed.size() + " Energy from attacker due to tails.",
                        playerId));
            }
        }
    }
}
