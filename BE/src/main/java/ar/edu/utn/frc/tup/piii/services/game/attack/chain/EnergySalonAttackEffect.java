package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class EnergySalonAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Energy Salon".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player != null && player.getDeck() != null) {
            Set<EnergyType> foundTypes = new HashSet<>();
            List<CardInstance> chosenCards = new ArrayList<>();

            Iterator<CardInstance> iterator = player.getDeck().iterator();
            while (iterator.hasNext() && foundTypes.size() < 3) {
                CardInstance ci = iterator.next();
                CardDTO def = ci.getCardDefinition();
                if (def != null && def.getSupertype() == CardSupertype.ENERGY && Boolean.TRUE.equals(def.getIsBasic())) {
                    EnergyType type = def.getEnergyType();
                    if (type != null && !foundTypes.contains(type)) {
                        foundTypes.add(type);
                        chosenCards.add(ci);
                        iterator.remove();
                    }
                }
            }

            for (CardInstance ci : chosenCards) {
                player.getHand().add(ci);
            }

            // Shuffle deck
            List<CardInstance> deckList = new ArrayList<>(player.getDeck());
            Collections.shuffle(deckList);
            player.setDeck(new ArrayDeque<>(deckList));

            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Delcatty used Energy Salon. Searched deck, put " + chosenCards.size() + " different basic Energy cards in hand, and shuffled deck.", 
                    player.getUserId()));
        }
    }
}
