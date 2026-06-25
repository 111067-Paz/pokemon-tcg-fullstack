package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class ClampCrushAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Clamp Crush".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        // Check if coin flip in StatusEffectManager was heads
        boolean coinHeads = context.getEvents().stream()
                .anyMatch(e -> "COIN_FLIP".equals(e.getType()) && e.getMessage().contains("HEADS"));

        if (coinHeads) {
            PokemonInPlay defender = context.getActiveDefender();
            if (defender != null && defender.getAttachedEnergies() != null && !defender.getAttachedEnergies().isEmpty()) {
                CardInstance discarded = defender.getAttachedEnergies().remove(0);
                context.getDefenderPlayer().getDiscardPile().add(discarded);
                
                String cardName = discarded.getCardDefinition() != null ? discarded.getCardDefinition().getName() : "Energy";
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Clamp Crush discarded one energy from defender: " + cardName, 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
