package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Yveltal-EX's "Evil Ball" Attack Effect:
 * This attack does 20 more damage times the amount of Energy attached to both Active Pokémon.
 */
@Component
public class EvilBallAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Evil Ball".equalsIgnoreCase(attackName);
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
        PokemonInPlay defender = context.getActiveDefender();
        int energyCount = 0;
        if (attacker != null && attacker.getAttachedEnergies() != null) {
            energyCount += attacker.getAttachedEnergies().size();
        }
        if (defender != null && defender.getAttachedEnergies() != null) {
            energyCount += defender.getAttachedEnergies().size();
        }
        context.setBaseDamage(context.getBaseDamage() + (energyCount * 20));
    }
}
