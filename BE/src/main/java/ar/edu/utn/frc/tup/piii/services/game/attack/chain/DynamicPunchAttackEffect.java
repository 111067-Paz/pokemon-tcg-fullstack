package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class DynamicPunchAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;
    private final StatusEffectManager statusEffectManager;

    @Autowired
    public DynamicPunchAttackEffect(CoinFlipper coinFlipper, StatusEffectManager statusEffectManager) {
        this.coinFlipper = coinFlipper;
        this.statusEffectManager = statusEffectManager;
    }

    public DynamicPunchAttackEffect(StatusEffectManager statusEffectManager) {
        this.coinFlipper = new CoinFlipService();
        this.statusEffectManager = statusEffectManager;
    }

    @Override
    public boolean supports(String attackName) {
        return "Dynamic Punch".equalsIgnoreCase(attackName);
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
        context.getEvents().add(new GameEvent("COIN_FLIP", "Dynamic Punch flip: " + (heads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));
        if (heads) {
            context.setBaseDamage(context.getBaseDamage() + 40);
            PokemonInPlay defender = context.getActiveDefender();
            if (defender != null && !defender.isImmuneToAttacks()) {
                statusEffectManager.applyCondition(defender, SpecialCondition.CONFUSED);
                context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                        "Dynamic Punch deals 40 more damage and defender is now Confused.",
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
