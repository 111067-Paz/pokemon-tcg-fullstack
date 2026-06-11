package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle energy acceleration effects (e.g., Max Elixir).
 */
@Component
public class EnergyAccelerationStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        // 1. Locate target Pokemon
        PokemonInPlay target = null;
        if (targetId != null) {
            if (player.getActivePokemon() != null && targetId.equals(player.getActivePokemon().getInPlayId())) {
                target = player.getActivePokemon();
            } else {
                target = player.getBench().stream()
                        .filter(p -> targetId.equals(p.getInPlayId()))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Selected target Pokemon in play not found."));
            }
        } else {
            // Default fallback to active Pokemon
            target = player.getActivePokemon();
        }

        // 2. Peek top of deck to see if it is a basic energy card, then attach it to the target
        if (target != null && !player.getDeck().isEmpty()) {
            CardInstance topCard = player.getDeck().peek();
            CardDTO def = topCard.getCardDefinition();

            if (def.getSupertype() == CardSupertype.ENERGY && Boolean.TRUE.equals(def.getIsBasic())) {
                CardInstance energyInstance = player.getDeck().poll(); // Draw energy from deck
                target.getAttachedEnergies().add(energyInstance); // Attach directly
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Max Elixir".equalsIgnoreCase(card.getName());
    }
}
