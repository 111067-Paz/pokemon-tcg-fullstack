package ar.edu.utn.frc.tup.piii.services.game.knockout;

import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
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

            // Discard the active pokemon and all its attachments
            if (active.getBaseCard() != null) {
                player.getDiscardPile().add(active.getBaseCard());
            }
            if (active.getAttachedEnergies() != null) {
                player.getDiscardPile().addAll(active.getAttachedEnergies());
            }
            if (active.getAttachedTool() != null) {
                player.getDiscardPile().add(active.getAttachedTool());
            }

            // Remove from active slot
            player.setActivePokemon(null);

            // Auto-promote first benched Pokémon if available
            if (!player.getBench().isEmpty()) {
                PokemonInPlay replacement = player.getBench().remove(0);
                replacement.setActive(true);
                player.setActivePokemon(replacement);
            }
        }

        // Also check bench just in case collateral damage knocked them out
        player.getBench().removeIf(pokemon -> {
            if (pokemon.isKnockedOut()) {
                int prizeCount = pokemon.isEx() ? 2 : 1;
                opponent.takePrizeCards(prizeCount);

                // Discard benched pokemon and all its attachments
                if (pokemon.getBaseCard() != null) {
                    player.getDiscardPile().add(pokemon.getBaseCard());
                }
                if (pokemon.getAttachedEnergies() != null) {
                    player.getDiscardPile().addAll(pokemon.getAttachedEnergies());
                }
                if (pokemon.getAttachedTool() != null) {
                    player.getDiscardPile().add(pokemon.getAttachedTool());
                }
                return true; // remove from bench
            }
            return false;
        });
    }
}

