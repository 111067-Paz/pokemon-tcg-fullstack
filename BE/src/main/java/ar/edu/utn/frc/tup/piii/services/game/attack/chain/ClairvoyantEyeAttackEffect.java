package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ClairvoyantEyeAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Clairvoyant Eye".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player != null && player.getDeck() != null) {
            List<CardInstance> deckList = new ArrayList<>(player.getDeck());
            int count = Math.min(3, deckList.size());
            List<String> cardNames = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                CardInstance ci = deckList.get(i);
                if (ci.getCardDefinition() != null) {
                    cardNames.add(ci.getCardDefinition().getName());
                }
            }
            String msg = "Looked at the top " + count + " cards of the deck: " + String.join(", ", cardNames);
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", msg, player.getUserId()));
        }
    }
}
