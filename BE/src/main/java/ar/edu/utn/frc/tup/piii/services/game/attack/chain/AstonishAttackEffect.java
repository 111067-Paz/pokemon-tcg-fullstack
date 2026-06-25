package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Component
public class AstonishAttackEffect implements AttackEffectStrategy {

    private final Random random = new Random();

    @Override
    public boolean supports(String attackName) {
        return "Astonish".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState opponent = context.getDefenderPlayer();
        if (opponent != null) {
            List<CardInstance> hand = opponent.getHand();
            if (hand != null && !hand.isEmpty()) {
                int randomIndex = random.nextInt(hand.size());
                CardInstance card = hand.remove(randomIndex);

                List<CardInstance> deckList = new ArrayList<>();
                if (opponent.getDeck() != null) {
                    deckList.addAll(opponent.getDeck());
                }
                deckList.add(card);
                Collections.shuffle(deckList);
                opponent.setDeck(new ArrayDeque<>(deckList));

                String cardName = card.getCardDefinition() != null ? card.getCardDefinition().getName() : "Unknown card";
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Astonish chose a random card from opponent's hand: " + cardName + ", which was shuffled back into opponent's deck.", 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
