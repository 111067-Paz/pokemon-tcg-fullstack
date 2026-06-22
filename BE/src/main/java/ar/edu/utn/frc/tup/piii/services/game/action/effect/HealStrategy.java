package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle healing effects on a target Pokemon (e.g., Potion).
 */
@Component
public class HealStrategy implements CardEffectStrategy {

    private static final int POTION_HEAL_AMOUNT = 30;
    private static final int SUPER_POTION_HEAL_AMOUNT = 60;

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        PokemonInPlay target = null;

        // If a targetId is provided, search active and bench Pokemon
        if (targetId != null) {
            if (player.getActivePokemon() != null && targetId.equals(player.getActivePokemon().getInPlayId())) {
                target = player.getActivePokemon();
            } else {
                target = player.getBench().stream()
                        .filter(p -> targetId.equals(p.getInPlayId()))
                        .findFirst()
                        .orElse(null);
            }
        } else {
            // Default fallback to active Pokemon
            target = player.getActivePokemon();
        }
        
        if (target != null && target.getDamageCounters() > 0) {
            boolean isSuperPotion = "Super Potion".equalsIgnoreCase(card.getName());
            int healAmount = isSuperPotion ? SUPER_POTION_HEAL_AMOUNT : POTION_HEAL_AMOUNT;
            
            int currentDamage = target.getDamageCounters() * 10;
            int newDamage = Math.max(0, currentDamage - healAmount);
            
            target.setDamageCounters(newDamage / 10);
            
            int maxHp = target.getBaseCard().getCardDefinition().getHp();
            target.setCurrentHp(Math.min(maxHp, target.getCurrentHp() + healAmount));

            // Super Potion discard energy requirement
            if (isSuperPotion && target.getAttachedEnergies() != null && !target.getAttachedEnergies().isEmpty()) {
                ar.edu.utn.frc.tup.piii.services.game.CardInstance energy = target.getAttachedEnergies().remove(0);
                player.getDiscardPile().add(energy);
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && ("Potion".equalsIgnoreCase(card.getName()) || "Super Potion".equalsIgnoreCase(card.getName()));
    }
}
