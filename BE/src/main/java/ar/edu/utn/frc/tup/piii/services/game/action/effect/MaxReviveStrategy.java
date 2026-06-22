package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle Max Revive effect: Put a Pokémon from your discard pile on top of your deck.
 */
@Component
public class MaxReviveStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        CardInstance chosen = null;

        if (targetId != null) {
            // Find by matching unique instance UUID
            chosen = player.getDiscardPile().stream()
                    .filter(ci -> targetId.equals(ci.getInstanceId()))
                    .findFirst()
                    .orElse(null);
        }

        // Fallback to first Pokemon in discard if no target or not found
        if (chosen == null) {
            chosen = player.getDiscardPile().stream()
                    .filter(ci -> ci.getCardDefinition().getSupertype() == CardSupertype.POKEMON)
                    .findFirst()
                    .orElse(null);
        }

        if (chosen != null) {
            player.getDiscardPile().remove(chosen);
            player.getDeck().addFirst(chosen); // Put on top of deck
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Max Revive".equalsIgnoreCase(card.getName());
    }
}
