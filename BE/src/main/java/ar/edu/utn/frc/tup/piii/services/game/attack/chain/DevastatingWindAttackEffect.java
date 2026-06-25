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

@Component
public class DevastatingWindAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Devastating Wind".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState opponent = context.getDefenderPlayer();
        if (opponent != null) {
            List<CardInstance> hand = opponent.getHand();
            if (opponent.getDeck() != null) {
                // Shuffle hand into deck
                List<CardInstance> deckList = new ArrayList<>(opponent.getDeck());
                deckList.addAll(hand);
                Collections.shuffle(deckList);
                opponent.setDeck(new ArrayDeque<>(deckList));
                hand.clear();

                // Draw 4 cards
                int drawCount = Math.min(4, opponent.getDeck().size());
                for (int i = 0; i < drawCount; i++) {
                    hand.add(opponent.getDeck().poll());
                }

                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Opponent shuffled hand into deck and drew " + drawCount + " cards.", 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
