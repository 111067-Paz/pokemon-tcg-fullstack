package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Malamar's "Distortion Beam" Attack Effect:
 * Flip a coin. If heads, your opponent's Active Pokémon is now Asleep. If tails, your opponent's Active Pokémon is now Confused.
 */
@Component
@RequiredArgsConstructor
public class DistortionBeamAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;
    private final StatusEffectManager statusEffectManager;

    @Override
    public boolean supports(String attackName) {
        return "Distortion Beam".equalsIgnoreCase(attackName);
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
        boolean heads = coinFlipper.flipCoin();
        Long playerId = context.getAttackerPlayer().getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Distortion Beam: " + (heads ? "HEADS" : "TAILS"), playerId));

        PokemonInPlay defender = context.getActiveDefender();
        if (defender != null && !defender.isImmuneToAttacks()) {
            SpecialCondition cond = heads ? SpecialCondition.ASLEEP : SpecialCondition.CONFUSED;
            statusEffectManager.applyCondition(defender, cond);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    defender.getBaseCard().getCardDefinition().getName() + " is now " + cond.name() + ".",
                    playerId));
        }
    }
}
