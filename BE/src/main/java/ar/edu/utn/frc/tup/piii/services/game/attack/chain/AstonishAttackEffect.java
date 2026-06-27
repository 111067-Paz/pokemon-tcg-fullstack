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

                // RNF-05: never reveal hand contents in the public event — every GameEvent is
                // broadcast to BOTH players (see WebSocketEventPublisher), so naming the card
                // here would leak the opponent's hand to the attacker.
                context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                        "Astonish shuffled a random card from opponent's hand back into their deck.",
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
