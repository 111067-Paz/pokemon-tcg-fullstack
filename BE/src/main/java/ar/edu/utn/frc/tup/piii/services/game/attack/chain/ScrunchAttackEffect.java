package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScrunchAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Scrunch".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        boolean heads = coinFlipper.flipCoin();
        Long playerId = context.getAttackerPlayer().getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Scrunch: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (heads) {
            PokemonInPlay attacker = context.getActiveAttacker();
            if (attacker != null) {
                attacker.setImmuneToAttacks(true);
            }
        }
    }
}
