package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Strategy to handle Team Flare Grunt card: Discard an Energy attached to your opponent's Active Pokémon.
 */
@Component
public class TeamFlareGruntStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer2State() 
                : state.getPlayer1State();

        PokemonInPlay active = opponent.getActivePokemon();
        if (active != null && active.getAttachedEnergies() != null && !active.getAttachedEnergies().isEmpty()) {
            CardInstance discardedEnergy = active.getAttachedEnergies().remove(0);
            opponent.getDiscardPile().add(discardedEnergy);
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && ("Team Flare Grunt".equalsIgnoreCase(card.getName()) || "Recluta del Team Flare".equalsIgnoreCase(card.getName()));
    }
}
