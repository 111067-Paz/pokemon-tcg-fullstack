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
public class HypnoHeadbuttAttackEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffectManager;

    @Override
    public boolean supports(String attackName) {
        return "Hypno Headbutt".equalsIgnoreCase(attackName);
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

        boolean chooseOption = Boolean.TRUE.equals(context.getChooseOption());
        if (chooseOption) {
            context.setBaseDamage(context.getBaseDamage() + 30);
            PokemonInPlay attacker = context.getActiveAttacker();
            if (attacker != null) {
                statusEffectManager.applyCondition(context.getAttackerPlayer(), attacker, SpecialCondition.ASLEEP);
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        attacker.getBaseCard().getCardDefinition().getName() + " chose to do 30 more damage and is now Asleep.", 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
