package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class TormentAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Torment".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null) {
            int disabledIndex = context.getChosenAttackIndex() != null ? context.getChosenAttackIndex() : 0;
            defender.setDisabledAttackIndex(disabledIndex);
        }
    }
}
