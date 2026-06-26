package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Inkay's "Confusion Wave" Attack Effect:
 * Both Active Pokémon are now Confused.
 */
@Component
@RequiredArgsConstructor
public class ConfusionWaveAttackEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffectManager;

    @Override
    public boolean supports(String attackName) {
        return "Confusion Wave".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return false;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        PokemonInPlay defender = context.getActiveDefender();
        Long playerId = context.getAttackerPlayer().getUserId();

        if (attacker != null && !attacker.isImmuneToAttacks()) {
            statusEffectManager.applyCondition(attacker, SpecialCondition.CONFUSED);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    attacker.getBaseCard().getCardDefinition().getName() + " is now Confused.",
                    playerId));
        }

        if (defender != null && !defender.isImmuneToAttacks()) {
            statusEffectManager.applyCondition(defender, SpecialCondition.CONFUSED);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    defender.getBaseCard().getCardDefinition().getName() + " is now Confused.",
                    playerId));
        }
    }
}
