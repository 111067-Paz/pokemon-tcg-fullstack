package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class RainbowSpearAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Rainbow Spear".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        PlayerState player = context.getAttackerPlayer();

        if (attacker != null && player != null && attacker.getAttachedEnergies() != null && !attacker.getAttachedEnergies().isEmpty()) {
            CardInstance energyToDiscard = attacker.getAttachedEnergies().remove(0);
            player.getDiscardPile().add(energyToDiscard);

            String energyName = energyToDiscard.getCardDefinition() != null ? energyToDiscard.getCardDefinition().getName() : "Energy";
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    attacker.getBaseCard().getCardDefinition().getName() + " discarded 1 Energy (" + energyName + ") due to Rainbow Spear.", 
                    player.getUserId()));
        }
    }
}
