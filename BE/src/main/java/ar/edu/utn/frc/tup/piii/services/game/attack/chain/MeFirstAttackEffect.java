package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class MeFirstAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Me First".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player != null && player.getDeck() != null && !player.getDeck().isEmpty()) {
            CardInstance drawnCard = player.getDeck().poll();
            player.getHand().add(drawnCard);

            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    player.getActivePokemon().getBaseCard().getCardDefinition().getName() + " used Me First and drew a card.", 
                    player.getUserId()));
        }
    }
}
