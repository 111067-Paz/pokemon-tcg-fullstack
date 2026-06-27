package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class RockBlastAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Autowired
    public RockBlastAttackEffect(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    public RockBlastAttackEffect() {
        this.coinFlipper = new CoinFlipService();
    }

    @Override
    public boolean supports(String attackName) {
        return "Rock Blast".equalsIgnoreCase(attackName) || "Rock Black".equalsIgnoreCase(attackName);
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
        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker == null) {
            return;
        }

        long energyCount = attacker.getAttachedEnergies().stream()
                .filter(ci -> ci.getCardDefinition() != null &&
                        (ci.getCardDefinition().getEnergyType() == ar.edu.utn.frc.tup.piii.enums.EnergyType.FIGHTING
                                || "Fighting Energy".equalsIgnoreCase(ci.getCardDefinition().getName())))
                .count();

        int headsCount = 0;
        for (int i = 0; i < energyCount; i++) {
            boolean heads = coinFlipper.flipCoin();
            context.getEvents().add(new GameEvent("COIN_FLIP", "Rock Blast flip " + (i + 1) + ": " + (heads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));
            if (heads) {
                headsCount++;
            }
        }
        int finalDamage = 50 * headsCount;
        context.setBaseDamage(finalDamage);
        context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                "Rock Blast deals " + finalDamage + " damage (" + headsCount + " heads).",
                context.getAttackerPlayer().getUserId()));
    }
}
