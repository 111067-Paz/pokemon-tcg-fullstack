package ar.edu.utn.frc.tup.piii.services.game.status;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.model.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.model.SpecialCondition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StatusEffectManager {
    private final CoinFlipper coinFlipper;

    public void processPreAttackStatus(AttackContext context) {
        PokemonInPlay attacker = context.getActiveAttacker();

        if (attacker.getConditions().contains(SpecialCondition.ASLEEP) || 
            attacker.getConditions().contains(SpecialCondition.PARALYZED)) {
            // Cannot attack if asleep or paralyzed
            context.setAttackFailed(true);
            context.setTurnEnded(true);
            return;
        }

        if (attacker.getConditions().contains(SpecialCondition.CONFUSED)) {
            boolean isHeads = coinFlipper.flipCoin();
            if (!isHeads) {
                // TAILS -> Attack fails, attacker receives 3 damage counters, turn ends.
                context.setAttackFailed(true);
                context.setTurnEnded(true);
                attacker.takeDamage(3); // 3 damage counters = 30 damage
            }
        }
    }
}
