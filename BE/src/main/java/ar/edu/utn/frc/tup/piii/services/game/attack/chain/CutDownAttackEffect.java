package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CutDownAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Cut Down".equalsIgnoreCase(attackName) || "Recorte".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        boolean heads = coinFlipper.flipCoin();
        Long playerId = context.getAttackerPlayer().getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Cut Down: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (heads) {
            PokemonInPlay defender = context.getActiveDefender();
            if (defender != null && !defender.getAttachedEnergies().isEmpty()) {
                CardInstance energy = defender.getAttachedEnergies().remove(0);
                if (context.getDefenderPlayer() != null && context.getDefenderPlayer().getDiscardPile() != null) {
                    context.getDefenderPlayer().getDiscardPile().add(energy);
                }
                context.getEvents().add(new GameEvent("DISCARD",
                        "Discarded 1 Energy card (" + energy.getCardDefinition().getName() + ") from opponent's Active Pokemon.",
                        playerId));
            }
        }
    }
}
