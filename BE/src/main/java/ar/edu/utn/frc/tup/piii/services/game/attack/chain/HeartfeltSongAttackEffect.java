package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class HeartfeltSongAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Heartfelt Song".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay defender = context.getActiveDefender();
        PlayerState defenderPlayer = context.getDefenderPlayer();

        if (defender != null && defenderPlayer != null && defender.getAttachedEnergies() != null && !defender.getAttachedEnergies().isEmpty()) {
            CardInstance energyToDiscard = defender.getAttachedEnergies().remove(0);
            defenderPlayer.getDiscardPile().add(energyToDiscard);

            String energyName = energyToDiscard.getCardDefinition() != null ? energyToDiscard.getCardDefinition().getName() : "Energy";
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Heartfelt Song discarded 1 Energy (" + energyName + ") from opponent's Active " + defender.getBaseCard().getCardDefinition().getName(), 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
