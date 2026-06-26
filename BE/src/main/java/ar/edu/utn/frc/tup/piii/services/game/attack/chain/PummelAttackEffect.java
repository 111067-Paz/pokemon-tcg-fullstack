package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class PummelAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Autowired
    public PummelAttackEffect(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    public PummelAttackEffect() {
        this.coinFlipper = new CoinFlipService();
    }

    @Override
    public boolean supports(String attackName) {
        return "Pummel".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return true;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        boolean heads = coinFlipper.flipCoin();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Pummel flip: " + (heads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));
        if (heads) {
            context.setBaseDamage(context.getBaseDamage() + 20);
            context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                    "Pummel deals 20 more damage.",
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
