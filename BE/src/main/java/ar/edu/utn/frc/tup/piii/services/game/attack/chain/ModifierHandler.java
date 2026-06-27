package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ModifierHandler extends AttackHandler {

    private final List<AttackEffectStrategy> strategies;

    @Override
    public void process(AttackContext context) {
        if (strategies != null) {
            for (AttackEffectStrategy strategy : strategies) {
                if (strategy.supports(context.getAttackName()) && strategy.isPreDamage()) {
                    strategy.execute(context);
                }
            }
        }
        applyAttackerModifiers(context);
        handleNext(context);
    }

    public void applyAttackerModifiers(AttackContext context) {
        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null) {
            if (attacker.getAttachedTool() != null && "Muscle Band".equalsIgnoreCase(attacker.getAttachedTool().getCardDefinition().getName())) {
                context.setBaseDamage(context.getBaseDamage() + 20);
            }
            if (attacker.isMoonblastEffectActive()) {
                context.setBaseDamage(context.getBaseDamage() - 20);
            }
        }
    }

    public int applyDefenderModifiers(AttackContext context, int damage) {
        PokemonInPlay defender = context.getActiveDefender();
        if (defender == null) {
            return damage;
        }
        if (defender.getAttachedTool() != null && "Hard Charm".equalsIgnoreCase(defender.getAttachedTool().getCardDefinition().getName())) {
            damage -= 20;
        }
        if (defender.getBaseCard() != null && defender.getBaseCard().getCardDefinition() != null) {
            List<AbilityDTO> abilities = defender.getBaseCard().getCardDefinition().getAbilities();
            if (abilities != null) {
                boolean hasFurCoat = abilities.stream()
                        .anyMatch(a -> "Fur Coat".equalsIgnoreCase(a.getName()));
                if (hasFurCoat) {
                    damage -= 20;
                }
            }
        }
        if (defender.isImmuneToAttacks()) {
            damage = 0;
        }
        if (defender.isHardenActive() && damage <= 60) {
            damage = 0;
        }
        return damage;
    }
}
