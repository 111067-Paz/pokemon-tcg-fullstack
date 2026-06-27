package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class RecoverAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Recover".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker != null && attacker.getAttachedEnergies() != null && !attacker.getAttachedEnergies().isEmpty()) {
            CardInstance energy = attacker.getAttachedEnergies().remove(0);
            context.getAttackerPlayer().getDiscardPile().add(energy);

            int maxHp = attacker.getBaseCard() != null && attacker.getBaseCard().getCardDefinition() != null
                    ? attacker.getBaseCard().getCardDefinition().getHp()
                    : 90;

            attacker.setDamageCounters(0);
            attacker.setCurrentHp(maxHp);

            String energyName = energy.getCardDefinition() != null ? energy.getCardDefinition().getName() : "Energy";
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Recover discarded " + energyName + " and healed all damage.", 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
