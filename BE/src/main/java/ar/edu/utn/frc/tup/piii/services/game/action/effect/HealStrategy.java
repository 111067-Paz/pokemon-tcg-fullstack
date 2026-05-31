package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Component;

/**
 * Strategy to handle healing effects on Pokemon (e.g., Potion).
 */
@Component
public class HealStrategy implements CardEffectStrategy {

    private static final int POTION_HEAL_AMOUNT = 30;

    @Override
    public void execute(GameState state, Long playerId, CardDTO card) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        PokemonInPlay activePokemon = player.getActivePokemon();
        
        if (activePokemon != null && activePokemon.getDamageCounters() > 0) {
            int currentDamage = activePokemon.getDamageCounters() * 10;
            int newDamage = Math.max(0, currentDamage - POTION_HEAL_AMOUNT);
            
            activePokemon.setDamageCounters(newDamage / 10);
            
            int maxHp = activePokemon.getBaseCard().getCardDefinition().getHp();
            activePokemon.setCurrentHp(Math.min(maxHp, activePokemon.getCurrentHp() + POTION_HEAL_AMOUNT));
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Potion".equalsIgnoreCase(card.getName());
    }
}
