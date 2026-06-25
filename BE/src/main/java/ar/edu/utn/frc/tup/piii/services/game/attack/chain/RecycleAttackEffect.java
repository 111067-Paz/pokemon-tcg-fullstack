package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class RecycleAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Recycle".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player.getDiscardPile() != null && !player.getDiscardPile().isEmpty()) {
            CardInstance card = player.getDiscardPile().remove(player.getDiscardPile().size() - 1);
            player.getDeck().push(card);
            
            String cardName = card.getCardDefinition() != null ? card.getCardDefinition().getName() : "Card";
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Recycle put " + cardName + " from discard pile on top of deck.", 
                    player.getUserId()));
        }
    }
}
