package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class HydroPumpAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Hydro Pump".equalsIgnoreCase(attackName);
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
            int waterEnergyCount = 0;
            for (CardInstance ci : attacker.getAttachedEnergies()) {
                if (ci.getCardDefinition() != null) {
                    EnergyType type = ci.getCardDefinition().getEnergyType();
                    String name = ci.getCardDefinition().getName();
                    if (type == EnergyType.WATER || "Rainbow Energy".equalsIgnoreCase(name)) {
                        waterEnergyCount++;
                    }
                }
            }
            context.setBaseDamage(context.getBaseDamage() + (waterEnergyCount * 20));
        }
    }
}
