package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Yveltal's "Darkness Blade" Attack Effect:
 * Flip a coin. If tails, this Pokémon can't attack during your next turn.
 */
@Component
@RequiredArgsConstructor
public class DarknessBladeAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Darkness Blade".equalsIgnoreCase(attackName);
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
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Darkness Blade: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (!heads) {
            PokemonInPlay attacker = context.getActiveAttacker();
            if (attacker != null) {
                attacker.setAttackBlocked(true);
                context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                        attacker.getBaseCard().getCardDefinition().getName() + " cannot attack during their next turn.",
                        playerId));
            }
        }
    }
}
