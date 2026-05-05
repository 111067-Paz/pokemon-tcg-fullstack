package ar.edu.utn.frc.tup.piii.services.game.damage;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.model.PokemonInPlay;
import org.springframework.stereotype.Component;

@Component
public class DamageCalculator {

    public void calculate(AttackContext ctx) {
        int damage = ctx.getBaseDamage();
        
        PokemonInPlay attacker = ctx.getActiveAttacker();
        PokemonInPlay defender = ctx.getActiveDefender();

        // 1. Base damage (above)
        // 2. Attacker modifiers (stub for future logic)
        
        // 3. Weakness x2
        if (defender.getWeakness() != null && defender.getWeakness().equalsIgnoreCase(attacker.getType())) {
            damage *= 2;
        }

        // 4. Resistance -20
        if (defender.getResistance() != null && defender.getResistance().equalsIgnoreCase(attacker.getType())) {
            damage -= 20;
        }

        // 5. Defender modifiers (stub for future logic)

        // 6. Minimum 0
        damage = Math.max(0, damage);

        ctx.setCalculatedDamage(damage);

        // Convert to damage counters and apply (1 counter = 10 damage)
        int counters = (int) Math.ceil((double) damage / 10);
        defender.takeDamage(counters);
    }
}

