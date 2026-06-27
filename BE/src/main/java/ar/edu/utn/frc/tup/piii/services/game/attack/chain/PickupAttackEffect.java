package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Component
public class PickupAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Pickup".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player != null && player.getDiscardPile() != null) {
            List<CardInstance> itemsFound = new ArrayList<>();
            Iterator<CardInstance> iterator = player.getDiscardPile().iterator();
            while (iterator.hasNext() && itemsFound.size() < 2) {
                CardInstance ci = iterator.next();
                CardDTO def = ci.getCardDefinition();
                if (def != null && def.getSupertype() == CardSupertype.TRAINER && def.getTrainerSubtype() == TrainerSubtype.ITEM) {
                    itemsFound.add(ci);
                    iterator.remove();
                }
            }

            for (CardInstance item : itemsFound) {
                player.getHand().add(item);
            }

            if (!itemsFound.isEmpty()) {
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Diggersby used Pickup, retrieving " + itemsFound.size() + " Item card(s) from the discard pile.", 
                        player.getUserId()));
            } else {
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Diggersby used Pickup, but no Item cards were found in the discard pile.", 
                        player.getUserId()));
            }
        }
    }
}
