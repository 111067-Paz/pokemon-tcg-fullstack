package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Krookodile's "Bother" Attack Effect:
 * Flip a coin. If heads, your opponent can’t play any Supporter cards from their hand during their next turn.
 */
@Component
@RequiredArgsConstructor
public class BotherAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Bother".equalsIgnoreCase(attackName);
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
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Bother: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (heads) {
            if (context.getDefenderPlayer() != null) {
                context.getDefenderPlayer().setSupporterBlocked(true);
                context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                        "Bother: opponent cannot play Supporter cards during their next turn.",
                        playerId));
            }
        }
    }
}
