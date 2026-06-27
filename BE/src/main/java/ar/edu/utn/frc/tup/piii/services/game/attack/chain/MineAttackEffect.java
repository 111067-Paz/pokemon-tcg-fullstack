package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.ArrayDeque;
import java.util.List;

@Component
public class MineAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Mine".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PlayerState opponent = context.getDefenderPlayer();
        if (opponent == null || opponent.getDeck() == null || opponent.getDeck().isEmpty()) {
            return;
        }

        CardInstance topCard = opponent.getDeck().peek();
        if (topCard != null) {
            // RNF-05: never reveal deck order in the public event — every GameEvent is
            // broadcast to BOTH players (see WebSocketEventPublisher), so naming the card
            // here would leak hidden information to the opponent too.
            context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                    "Player looked at the top card of opponent's deck.",
                    context.getAttackerPlayer().getUserId()));

            List<CardInstance> list = new ArrayList<>(opponent.getDeck());
            Collections.shuffle(list);
            opponent.setDeck(new ArrayDeque<>(list));
            context.getEvents().add(new GameEvent("DECK_SHUFFLED",
                    "Opponent shuffled their deck.",
                    opponent.getUserId()));
        }
    }
}
