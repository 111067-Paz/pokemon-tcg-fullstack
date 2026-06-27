package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class DoubleDrawAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Double Draw".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PlayerState player = context.getAttackerPlayer();
        if (player == null || player.getDeck() == null) {
            return;
        }

        int drawn = 0;
        for (int i = 0; i < 2; i++) {
            if (!player.getDeck().isEmpty()) {
                CardInstance card = player.getDeck().poll();
                player.getHand().add(card);
                drawn++;
            }
        }
        context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                "Drew " + drawn + " cards.",
                player.getUserId()));
    }
}
