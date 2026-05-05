package ar.edu.utn.frc.tup.piii.services.game.knockout;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.model.PokemonInPlay;
import org.springframework.stereotype.Component;

@Component
public class KnockoutService {

    public void checkAndProcessKnockouts(GameState state) {
        processKnockoutForPlayer(state.getPlayer1State(), state.getPlayer2State());
        processKnockoutForPlayer(state.getPlayer2State(), state.getPlayer1State());
    }

    private void processKnockoutForPlayer(PlayerState player, PlayerState opponent) {
        if (player == null || opponent == null) return;

        PokemonInPlay active = player.getActivePokemon();
        if (active != null && active.isKnockedOut()) {
            // Give prize cards to the opponent
            int prizeCount = active.isEx() ? 2 : 1;
            opponent.takePrizeCards(prizeCount);

            // Discard the active pokemon (stub removing from active slot)
            player.setActivePokemon(null);
            
            // The frontend/player action will handle promoting a benched pokemon later,
            // or the game ends in VictoryConditionChecker if the bench is empty.
        }

        // Also check bench just in case collateral damage knocked them out
        player.getBench().removeIf(pokemon -> {
            if (pokemon.isKnockedOut()) {
                int prizeCount = pokemon.isEx() ? 2 : 1;
                opponent.takePrizeCards(prizeCount);
                return true; // remove from bench
            }
            return false;
        });
    }
}

