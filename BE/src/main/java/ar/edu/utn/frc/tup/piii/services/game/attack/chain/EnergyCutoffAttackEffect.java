package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Furfrou's "Energy Cutoff" Attack Effect:
 * Flip a coin. If heads, discard an Energy attached to your opponent's Active Pokémon.
 */
@Component
@RequiredArgsConstructor
public class EnergyCutoffAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Energy Cutoff".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        boolean isHeads = coinFlipper.flipCoin();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Energy Cutoff flip: " + (isHeads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));

        if (isHeads) {
            PokemonInPlay defender = context.getActiveDefender();
            if (defender != null && defender.getAttachedEnergies() != null && !defender.getAttachedEnergies().isEmpty()) {
                CardInstance discarded = defender.getAttachedEnergies().remove(0);
                context.getDefenderPlayer().getDiscardPile().add(discarded);
                
                String cardName = discarded.getCardDefinition() != null ? discarded.getCardDefinition().getName() : "Energy";
                context.getEvents().add(new GameEvent("CARD_DISCARDED", 
                        "Discarded " + cardName + " from opponent's Active Pokémon " + defender.getBaseCard().getCardDefinition().getName(), 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
