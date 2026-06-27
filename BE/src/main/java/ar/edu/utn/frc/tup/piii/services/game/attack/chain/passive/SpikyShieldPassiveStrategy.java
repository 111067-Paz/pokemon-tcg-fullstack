package ar.edu.utn.frc.tup.piii.services.game.attack.chain.passive;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

@Component
public class SpikyShieldPassiveStrategy implements PostDamagePassiveStrategy {

    @Override
    public boolean supports(String abilityName) {
        return "Spiky Shield".equalsIgnoreCase(abilityName);
    }

    @Override
    public void execute(AttackContext context, PokemonInPlay owner) {
        // Spiky Shield triggers only if owner is the defender.
        if (!owner.equals(context.getActiveDefender())) {
            return;
        }

        if (context.isAttackFailed() || context.getCalculatedDamage() <= 0) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            attacker.takeDamage(3);
        }
    }
}
