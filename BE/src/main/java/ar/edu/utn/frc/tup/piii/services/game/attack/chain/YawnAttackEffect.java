package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class YawnAttackEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffectManager;

    @Override
    public boolean supports(String attackName) {
        return "Yawn".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null && !defender.isImmuneToAttacks()) {
            statusEffectManager.applyCondition(context.getDefenderPlayer(), defender, SpecialCondition.ASLEEP);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    defender.getBaseCard().getCardDefinition().getName() + " is now Asleep.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
