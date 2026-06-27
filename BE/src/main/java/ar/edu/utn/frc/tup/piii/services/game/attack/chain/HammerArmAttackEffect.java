package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Gurdurr's "Hammer Arm" Attack Effect:
 * Discards the top card of your opponent's deck.
 */
@Component
public class HammerArmAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Hammer Arm".equalsIgnoreCase(attackName);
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
        PlayerState opponent = context.getDefenderPlayer();
        if (opponent == null || opponent.getDeck() == null || opponent.getDeck().isEmpty()) {
            return;
        }

        CardInstance card = opponent.getDeck().poll();
        if (card != null) {
            opponent.getDiscardPile().add(card);
            context.getEvents().add(new GameEvent("CARD_DISCARDED",
                    "Discarded top card from opponent's deck: " + card.getCardDefinition().getName(),
                    opponent.getUserId()));
        }
    }
}
