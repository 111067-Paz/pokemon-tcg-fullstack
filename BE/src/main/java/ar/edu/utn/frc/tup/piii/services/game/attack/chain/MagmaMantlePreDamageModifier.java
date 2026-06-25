package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class MagmaMantlePreDamageModifier implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Magma Mantle".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return true;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        if (Boolean.TRUE.equals(context.getChooseOption())) {
            PlayerState player = context.getAttackerPlayer();
            if (player != null && player.getDeck() != null && !player.getDeck().isEmpty()) {
                CardInstance discardedCard = player.getDeck().poll();
                player.getDiscardPile().add(discardedCard);

                boolean isFireEnergy = false;
                String cardName = "Unknown Card";
                if (discardedCard != null && discardedCard.getCardDefinition() != null) {
                    cardName = discardedCard.getCardDefinition().getName();
                    EnergyType type = discardedCard.getCardDefinition().getEnergyType();
                    if (type == EnergyType.FIRE || "Rainbow Energy".equalsIgnoreCase(cardName)) {
                        isFireEnergy = true;
                    }
                }

                if (isFireEnergy) {
                    context.setBaseDamage(context.getBaseDamage() + 50);
                    context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                            "Discarded top card: " + cardName + " (Fire Energy). Magma Mantle does +50 damage!", 
                            player.getUserId()));
                } else {
                    context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                            "Discarded top card: " + cardName + " (Not Fire Energy). Magma Mantle does no extra damage.", 
                            player.getUserId()));
                }
            } else {
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Deck is empty. Magma Mantle cannot discard a card.", 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
