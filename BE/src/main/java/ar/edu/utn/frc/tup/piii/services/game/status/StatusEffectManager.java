package ar.edu.utn.frc.tup.piii.services.game.status;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StatusEffectManager {
    private final CoinFlipper coinFlipper;

    public void applyCondition(PokemonInPlay pokemon, SpecialCondition condition) {
        if (condition == SpecialCondition.ASLEEP || condition == SpecialCondition.CONFUSED || condition == SpecialCondition.PARALYZED) {
            pokemon.getConditions().remove(SpecialCondition.ASLEEP);
            pokemon.getConditions().remove(SpecialCondition.CONFUSED);
            pokemon.getConditions().remove(SpecialCondition.PARALYZED);
        }
        pokemon.getConditions().add(condition);
    }

    public void clearAllConditions(PokemonInPlay pokemon) {
        pokemon.getConditions().clear();
    }

    public void processBetweenTurns(PokemonInPlay pokemon) {
        if (pokemon == null || pokemon.getConditions().isEmpty()) {
            return;
        }

        // 1. POISONED
        if (pokemon.getConditions().contains(SpecialCondition.POISONED)) {
            pokemon.setDamageCounters(pokemon.getDamageCounters() + 1);
        }

        // 2. BURNED
        if (pokemon.getConditions().contains(SpecialCondition.BURNED)) {
            pokemon.setDamageCounters(pokemon.getDamageCounters() + 2);
            if (coinFlipper.flipCoin()) {
                pokemon.getConditions().remove(SpecialCondition.BURNED);
            }
        }

        // 3. ASLEEP
        if (pokemon.getConditions().contains(SpecialCondition.ASLEEP)) {
            if (coinFlipper.flipCoin()) {
                pokemon.getConditions().remove(SpecialCondition.ASLEEP);
            }
        }

        // 4. PARALYZED
        // Paralyzed is cleared at the end of the player's turn. 
        // Assuming between-turns is called for the active player passing the turn.
        if (pokemon.getConditions().contains(SpecialCondition.PARALYZED)) {
            pokemon.getConditions().remove(SpecialCondition.PARALYZED);
        }
    }

    public void processPreAttackStatus(AttackContext context) {
        PokemonInPlay attacker = context.getActiveAttacker();

        if (attacker.getConditions().contains(SpecialCondition.ASLEEP) || 
            attacker.getConditions().contains(SpecialCondition.PARALYZED)) {
            // Cannot attack if asleep or paralyzed
            context.setAttackFailed(true);
            context.setTurnEnded(true);
            return;
        }

        if (attacker.getConditions().contains(SpecialCondition.CONFUSED)) {
            boolean isHeads = coinFlipper.flipCoin();
            if (!isHeads) {
                // TAILS -> Attack fails, attacker receives 3 damage counters, turn ends.
                context.setAttackFailed(true);
                context.setTurnEnded(true);
                attacker.setDamageCounters(attacker.getDamageCounters() + 3); // 3 damage counters = 30 damage
            }
        }
    }
}
