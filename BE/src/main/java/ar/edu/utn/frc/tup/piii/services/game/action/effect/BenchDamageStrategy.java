package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle bench damage effects (e.g., Greninja's Water Shuriken).
 */
@Component
public class BenchDamageStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer2State() 
                : state.getPlayer1State();

        // 1. Discard a Water Energy from hand to pay the cost
        CardInstance waterEnergy = player.getHand().stream()
                .filter(c -> c.getCardDefinition().getSupertype() == CardSupertype.ENERGY 
                        && c.getCardDefinition().getEnergyType() == EnergyType.WATER)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No Water Energy in hand to pay the cost."));
        
        player.getHand().remove(waterEnergy);
        player.getDiscardPile().add(waterEnergy);

        // 2. Find selected target in opponent's field
        PokemonInPlay target = null;
        if (targetId != null) {
            if (opponent.getActivePokemon() != null && targetId.equals(opponent.getActivePokemon().getInPlayId())) {
                target = opponent.getActivePokemon();
            } else {
                target = opponent.getBench().stream()
                        .filter(p -> targetId.equals(p.getInPlayId()))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Selected target Pokemon not found in play."));
            }
        } else {
            // Default fallback if no targetId selected: opponent's active Pokemon
            target = opponent.getActivePokemon();
        }

        if (target != null) {
            target.setDamageCounters(target.getDamageCounters() + 3);
            target.setCurrentHp(Math.max(0, target.getCurrentHp() - 30));
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Water Shuriken".equalsIgnoreCase(card.getName());
    }
}
