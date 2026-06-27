package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SpinyRushAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Spiny Rush".equalsIgnoreCase(attackName);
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

        int headsCount = 0;
        List<String> outcomes = new ArrayList<>();
        while (true) {
            boolean heads = coinFlipper.flipCoin();
            if (heads) {
                headsCount++;
                outcomes.add("HEADS");
            } else {
                outcomes.add("TAILS");
                break;
            }
        }

        Long playerId = context.getAttackerPlayer().getUserId();
        String outcomesStr = String.join(", ", outcomes);
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin until tails for Spiny Rush: " + outcomesStr, playerId));

        context.setBaseDamage(20 + (20 * headsCount));
    }
}
