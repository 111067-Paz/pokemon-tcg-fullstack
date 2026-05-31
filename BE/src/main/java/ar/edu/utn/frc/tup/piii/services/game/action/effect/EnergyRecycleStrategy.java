package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.UUID;

/**
 * Strategy to handle energy recycling effects from the discard pile (e.g., Energy Retrieval).
 */
@Component
public class EnergyRecycleStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        int retrievedCount = 0;
        Iterator<CardInstance> discardIterator = player.getDiscardPile().iterator();

        while (discardIterator.hasNext() && retrievedCount < 2) {
            CardInstance cardInDiscard = discardIterator.next();
            CardDTO def = cardInDiscard.getCardDefinition();

            if (def.getSupertype() == CardSupertype.ENERGY && Boolean.TRUE.equals(def.getIsBasic())) {
                player.getHand().add(cardInDiscard);
                discardIterator.remove();
                retrievedCount++;
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Energy Retrieval".equalsIgnoreCase(card.getName());
    }
}
