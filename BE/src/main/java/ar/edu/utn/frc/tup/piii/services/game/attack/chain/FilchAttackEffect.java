package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Sableye's "Filch" Attack Effect:
 * Draw a card.
 */
@Component
public class FilchAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Filch".equalsIgnoreCase(attackName);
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
            context.getEvents().add(new GameEvent("DRAW_CARD", "Filch: drew a card.", player.getUserId()));
        }
    }
}
