package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle Emolga-EX's "Electron Crush" Attack Effect:
 * You may discard an Energy attached to this Pokémon. If you do, this attack does 30 more damage.
 */
@Component
public class ElectronCrushAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Electron Crush".equalsIgnoreCase(attackName) || "Machaque Electrón".equalsIgnoreCase(attackName);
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

        PokemonInPlay attacker = context.getActiveAttacker();
        PlayerState player = context.getAttackerPlayer();

        if (Boolean.TRUE.equals(context.getChooseOption())) {
            if (attacker != null && attacker.getAttachedEnergies() != null && !attacker.getAttachedEnergies().isEmpty()) {
                CardInstance discarded = attacker.getAttachedEnergies().remove(0);
                if (player != null && player.getDiscardPile() != null) {
                    player.getDiscardPile().add(discarded);
                }
                context.setBaseDamage(context.getBaseDamage() + 30);

                String energyName = discarded.getCardDefinition() != null ? discarded.getCardDefinition().getName() : "Energy";
                context.getEvents().add(new GameEvent("ENERGY_DISCARDED",
                        "Electron Crush: discarded " + energyName + " to do 30 more damage.",
                        player.getUserId()));
            }
        }
    }
}
