package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class CoreSplashAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Core Splash".equalsIgnoreCase(attackName);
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
        if (attacker != null && attacker.getAttachedEnergies() != null) {
            boolean hasPsychic = attacker.getAttachedEnergies().stream()
                    .anyMatch(ci -> ci.getCardDefinition() != null 
                            && (ci.getCardDefinition().getEnergyType() == EnergyType.PSYCHIC 
                                    || "Rainbow Energy".equalsIgnoreCase(ci.getCardDefinition().getName())));
            if (hasPsychic) {
                context.setBaseDamage(context.getBaseDamage() + 30);
            }
        }
    }
}
