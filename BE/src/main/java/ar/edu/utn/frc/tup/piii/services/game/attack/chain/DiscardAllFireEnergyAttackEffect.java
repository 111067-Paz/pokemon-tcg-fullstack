package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// @Component
public class DiscardAllFireEnergyAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Flare Blitz".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null && attacker.getAttachedEnergies() != null) {
            PlayerState player = context.getAttackerPlayer();
            List<CardInstance> discardedList = new ArrayList<>();
            Iterator<CardInstance> iterator = attacker.getAttachedEnergies().iterator();
            while (iterator.hasNext()) {
                CardInstance ci = iterator.next();
                if (ci.getCardDefinition() != null) {
                    EnergyType type = ci.getCardDefinition().getEnergyType();
                    String name = ci.getCardDefinition().getName();
                    if (type == EnergyType.FIRE || "Rainbow Energy".equalsIgnoreCase(name)) {
                        iterator.remove();
                        discardedList.add(ci);
                    }
                }
            }
            if (!discardedList.isEmpty()) {
                player.getDiscardPile().addAll(discardedList);
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        attacker.getBaseCard().getCardDefinition().getName() + " discarded all (" + discardedList.size() + ") Fire Energy.", 
                        player.getUserId()));
            }
        }
    }
}
