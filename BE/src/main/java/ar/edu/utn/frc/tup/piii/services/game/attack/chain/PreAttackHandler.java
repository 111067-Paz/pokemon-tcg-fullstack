package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class PreAttackHandler extends AttackHandler {

    private final CoinFlipper coinFlipper;

    @Autowired
    public PreAttackHandler(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    public PreAttackHandler() {
        this.coinFlipper = new CoinFlipService();
    }

    @Override
    public void process(AttackContext context) {
        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            if (attacker.isAttackBlocked()) {
                context.setAttackFailed(true);
                context.setTurnEnded(true);
                context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                        attacker.getBaseCard().getCardDefinition().getName() + " cannot attack this turn.",
                        context.getAttackerPlayer().getUserId()));
                return;
            }

            if (attacker.isMentalPanicActive()) {
                boolean heads = coinFlipper.flipCoin();
                context.getEvents().add(new GameEvent("COIN_FLIP", "Mental Panic flip: " + (heads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));
                if (!heads) {
                    context.setAttackFailed(true);
                    context.setTurnEnded(true);
                    context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                            attacker.getBaseCard().getCardDefinition().getName() + "'s attack failed due to Mental Panic.",
                            context.getAttackerPlayer().getUserId()));
                    return;
                }
            }
        }
        handleNext(context);
    }
}

