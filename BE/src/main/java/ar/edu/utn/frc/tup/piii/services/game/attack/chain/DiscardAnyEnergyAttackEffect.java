package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

// @Component
public class DiscardAnyEnergyAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Fireworks".equalsIgnoreCase(attackName) || "Flamethrower".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker == null) {
            return;
        }

        // Simisear's Flamethrower discards FIRE energy specifically.
        // Slugma's Flamethrower discards ANY energy.
        if ("Flamethrower".equalsIgnoreCase(context.getAttackName())) {
            if (attacker.getBaseCard() != null && attacker.getBaseCard().getCardDefinition() != null) {
                String attackerName = attacker.getBaseCard().getCardDefinition().getName();
                if (!"Slugma".equalsIgnoreCase(attackerName)) {
                    return; // Handled by DiscardFireEnergyAttackEffect
                }
            }
        }

        if (attacker.getAttachedEnergies() != null && !attacker.getAttachedEnergies().isEmpty()) {
            PlayerState player = context.getAttackerPlayer();
            CardInstance discarded = attacker.getAttachedEnergies().remove(0);
            player.getDiscardPile().add(discarded);
            
            String cardName = discarded.getCardDefinition() != null ? discarded.getCardDefinition().getName() : "Energy";
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    attacker.getBaseCard().getCardDefinition().getName() + " discarded an Energy: " + cardName, 
                    player.getUserId()));
        }
    }
}
