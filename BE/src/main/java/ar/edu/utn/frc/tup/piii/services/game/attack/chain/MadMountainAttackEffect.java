package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class MadMountainAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Autowired
    public MadMountainAttackEffect(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    public MadMountainAttackEffect() {
        this.coinFlipper = new CoinFlipService();
    }

    @Override
    public boolean supports(String attackName) {
        return "Mad Mountain".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PlayerState opponent = context.getDefenderPlayer();
        PokemonInPlay attacker = context.getActiveAttacker();
        if (opponent == null || attacker == null) {
            return;
        }

        boolean flip1 = coinFlipper.flipCoin();
        boolean flip2 = coinFlipper.flipCoin();
        Long playerId = context.getAttackerPlayer().getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Mad Mountain flip 1: " + (flip1 ? "HEADS" : "TAILS"), playerId));
        context.getEvents().add(new GameEvent("COIN_FLIP", "Mad Mountain flip 2: " + (flip2 ? "HEADS" : "TAILS"), playerId));

        if (flip1 && flip2) {
            int counters = attacker.getDamageCounters();
            int discardedCount = 0;
            for (int i = 0; i < counters; i++) {
                if (opponent.getDeck() != null && !opponent.getDeck().isEmpty()) {
                    CardInstance card = opponent.getDeck().poll();
                    opponent.getDiscardPile().add(card);
                    discardedCount++;
                } else {
                    break;
                }
            }
            context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                    "Discarded " + discardedCount + " cards from opponent's deck due to Mad Mountain.",
                    playerId));
        }
    }
}
