package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.Iterator;

// @Component
public class DiscardFireEnergyAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Fire Tail Slap".equalsIgnoreCase(attackName) ||
                ("Flamethrower".equalsIgnoreCase(attackName) && !isSimisearOpponent(attackName));
    }

    private boolean isSimisearOpponent(String attackName) {
        // Just generic check for Simisear vs Slugma (Slugma discards ANY energy, Simisear discards FIRE energy)
        // We will separate Flamethrower support based on attacker name if needed,
        // or we can check the attacker's card name.
        return false;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        // Simisear has "Flamethrower" and discards FIRE energy.
        // Slugma has "Flamethrower" but discards ANY energy.
        // So we only handle Fire Tail Slap and Simisear's Flamethrower here.
        if (attacker != null && attacker.getBaseCard() != null && attacker.getBaseCard().getCardDefinition() != null) {
            String attackerName = attacker.getBaseCard().getCardDefinition().getName();
            if ("Slugma".equalsIgnoreCase(attackerName) && "Flamethrower".equalsIgnoreCase(context.getAttackName())) {
                // Slugma's Flamethrower discards ANY energy, which is handled by DiscardAnyEnergyAttackEffect
                return;
            }
        }

        if (attacker != null && attacker.getAttachedEnergies() != null) {
            PlayerState player = context.getAttackerPlayer();
            Iterator<CardInstance> iterator = attacker.getAttachedEnergies().iterator();
            while (iterator.hasNext()) {
                CardInstance ci = iterator.next();
                if (ci.getCardDefinition() != null) {
                    EnergyType type = ci.getCardDefinition().getEnergyType();
                    String name = ci.getCardDefinition().getName();
                    if (type == EnergyType.FIRE || "Rainbow Energy".equalsIgnoreCase(name)) {
                        iterator.remove();
                        player.getDiscardPile().add(ci);
                        context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                                attacker.getBaseCard().getCardDefinition().getName() + " discarded a Fire Energy: " + name, 
                                player.getUserId()));
                        break;
                    }
                }
            }
        }
    }
}
