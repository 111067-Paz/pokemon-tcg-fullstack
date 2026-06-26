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

/**
 * Strategy to handle Zorua's "Nasty Plot" Attack Effect:
 * Search your deck for a card and put it into your hand. Shuffle your deck afterward.
 */
@Component
public class NastyPlotAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Nasty Plot".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return false;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PlayerState player = context.getAttackerPlayer();
        if (player != null && player.getDeck() != null && !player.getDeck().isEmpty()) {
            CardInstance card = player.getDeck().poll();
            player.getHand().add(card);

            // Shuffle
            List<CardInstance> deckList = new ArrayList<>(player.getDeck());
            Collections.shuffle(deckList);
            player.setDeck(new ArrayDeque<>(deckList));

            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    "Nasty Plot: searched deck for a card, put it in hand, and shuffled deck.",
                    player.getUserId()));
        }
    }
}
