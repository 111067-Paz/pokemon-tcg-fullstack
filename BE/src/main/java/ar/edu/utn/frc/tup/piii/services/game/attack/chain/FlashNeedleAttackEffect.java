package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class FlashNeedleAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Flash Needle".equalsIgnoreCase(attackName);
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
        for (int i = 0; i < 3; i++) {
            boolean heads = coinFlipper.flipCoin();
            if (heads) {
                headsCount++;
                outcomes.add("HEADS");
            } else {
                outcomes.add("TAILS");
            }
        }
        
        Long playerId = context.getAttackerPlayer().getUserId();
        String outcomesStr = String.join(", ", outcomes);
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped 3 coins: " + outcomesStr, playerId));

        // Damage is 40 * heads
        context.setBaseDamage(40 * headsCount);

        // If all 3 are heads, prevent all effects of attacks, including damage, done to this Pokemon during opponent's next turn
        if (headsCount == 3) {
            PokemonInPlay attacker = context.getActiveAttacker();
            if (attacker != null) {
                attacker.setImmuneToAttacks(true);
            }
        }
    }
}
