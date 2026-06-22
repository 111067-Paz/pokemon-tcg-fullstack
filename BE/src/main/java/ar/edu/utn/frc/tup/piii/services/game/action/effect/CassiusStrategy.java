package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Strategy to handle Cassius card: Shuffle 1 of your Pokémon in play and all cards attached to it into your deck.
 */
@Component
public class CassiusStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        PokemonInPlay target = null;
        boolean isActive = false;

        if (targetId != null) {
            if (player.getActivePokemon() != null && targetId.equals(player.getActivePokemon().getInPlayId())) {
                target = player.getActivePokemon();
                isActive = true;
            } else {
                for (PokemonInPlay pip : player.getBench()) {
                    if (targetId.equals(pip.getInPlayId())) {
                        target = pip;
                        break;
                    }
                }
            }
        }

        if (target != null) {
            // Remove from play
            if (isActive) {
                player.setActivePokemon(null);
            } else {
                player.getBench().remove(target);
            }

            // Collect all cards to shuffle back
            List<CardInstance> cardsToShuffle = new ArrayList<>();
            if (target.getBaseCard() != null) {
                cardsToShuffle.add(target.getBaseCard());
            }
            if (target.getPreEvolutions() != null) {
                cardsToShuffle.addAll(target.getPreEvolutions());
            }
            if (target.getAttachedEnergies() != null) {
                cardsToShuffle.addAll(target.getAttachedEnergies());
            }
            if (target.getAttachedTool() != null) {
                cardsToShuffle.add(target.getAttachedTool());
            }

            // Add to deck and shuffle
            player.getDeck().addAll(cardsToShuffle);
            List<CardInstance> deckList = new ArrayList<>(player.getDeck());
            Collections.shuffle(deckList);
            player.getDeck().clear();
            player.getDeck().addAll(deckList);
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && ("Cassius".equalsIgnoreCase(card.getName()) || "Casio".equalsIgnoreCase(card.getName()));
    }
}
