package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class DigOutAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Dig Out".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PlayerState player = context.getAttackerPlayer();
        PokemonInPlay attacker = context.getActiveAttacker();
        if (player == null || player.getDeck() == null || player.getDeck().isEmpty() || attacker == null) {
            return;
        }

        CardInstance card = player.getDeck().poll();
        if (card != null) {
            if (card.getCardDefinition() != null && card.getCardDefinition().getSupertype() == ar.edu.utn.frc.tup.piii.enums.CardSupertype.ENERGY
                    && (card.getCardDefinition().getEnergyType() == ar.edu.utn.frc.tup.piii.enums.EnergyType.FIGHTING
                        || "Fighting Energy".equalsIgnoreCase(card.getCardDefinition().getName()))) {
                attacker.getAttachedEnergies().add(card);
                context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                        "Discarded " + card.getCardDefinition().getName() + " and attached it to " + attacker.getBaseCard().getCardDefinition().getName() + ".",
                        player.getUserId()));
            } else {
                player.getDiscardPile().add(card);
                context.getEvents().add(new GameEvent("CARD_DISCARDED",
                        "Discarded " + card.getCardDefinition().getName() + " from the top of the deck.",
                        player.getUserId()));
            }
        }
    }
}
