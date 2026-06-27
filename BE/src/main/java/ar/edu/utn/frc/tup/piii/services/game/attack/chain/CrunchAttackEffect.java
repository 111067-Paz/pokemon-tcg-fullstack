package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Krokorok's "Crunch" Attack Effect:
 * Flip a coin. If heads, discard an Energy attached to your opponent's Active Pokémon.
 */
@Component
@RequiredArgsConstructor
public class CrunchAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Crunch".equalsIgnoreCase(attackName);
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
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Crunch: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (heads) {
            PokemonInPlay defender = context.getActiveDefender();
            if (defender != null && defender.getAttachedEnergies() != null && !defender.getAttachedEnergies().isEmpty()) {
                CardInstance discarded = defender.getAttachedEnergies().remove(0);
                context.getDefenderPlayer().getDiscardPile().add(discarded);
                String cardName = discarded.getCardDefinition() != null ? discarded.getCardDefinition().getName() : "Energy";
                context.getEvents().add(new GameEvent("ENERGY_DISCARDED",
                        "Crunch: discarded " + cardName + " from opponent's Active Pokémon.",
                        playerId));
            }
        }
    }
}
