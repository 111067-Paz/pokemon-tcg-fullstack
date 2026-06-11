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
 * Strategy to handle deck searching effects (e.g., Professor's Letter).
 */
@Component
public class SearchDeckStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        int energyFound = 0;
        Iterator<CardInstance> deckIterator = player.getDeck().iterator();

        while (deckIterator.hasNext() && energyFound < 2) {
            CardInstance currentCard = deckIterator.next();
            CardDTO def = currentCard.getCardDefinition();

            if (def.getSupertype() == CardSupertype.ENERGY && Boolean.TRUE.equals(def.getIsBasic())) {
                player.getHand().add(currentCard);
                deckIterator.remove();
                energyFound++;
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Professor's Letter".equalsIgnoreCase(card.getName());
    }
}
