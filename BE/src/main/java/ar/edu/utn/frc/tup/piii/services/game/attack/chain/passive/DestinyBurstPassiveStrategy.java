package ar.edu.utn.frc.tup.piii.services.game.attack.chain.passive;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Voltorb's "Destiny Burst" Passive Ability:
 * If this Pokémon is your Active Pokémon and is Knocked Out by an opponent's attack,
 * flip a coin. If heads, put 5 damage counters on the Attacking Pokémon.
 */
@Component
@RequiredArgsConstructor
public class DestinyBurstPassiveStrategy implements PostDamagePassiveStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String abilityName) {
        return "Destiny Burst".equalsIgnoreCase(abilityName);
    }

    @Override
    public void execute(AttackContext context, PokemonInPlay owner) {
        // Destiny Burst triggers only if owner is the active defender
        if (!owner.equals(context.getActiveDefender())) {
            return;
        }

        // Must be knocked out by the attack
        if (!owner.isKnockedOut()) {
            return;
        }

        boolean isHeads = coinFlipper.flipCoin();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Destiny Burst flip: " + (isHeads ? "HEADS" : "TAILS"), context.getDefenderPlayer().getUserId()));

        if (isHeads) {
            PokemonInPlay attacker = context.getActiveAttacker();
            if (attacker != null) {
                attacker.takeDamage(5);
                context.getEvents().add(new GameEvent("ABILITY_USED",
                        "Destiny Burst triggered: put 5 damage counters on attacking " + attacker.getBaseCard().getCardDefinition().getName(),
                        context.getDefenderPlayer().getUserId()));
            }
        }
    }
}
