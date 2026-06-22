package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Strategy to handle Great Ball effect: Look at the top 7 cards of your deck.
 * Choose a Pokemon and put it into your hand. Shuffle the rest back.
 */
@Component
public class GreatBallStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        List<CardInstance> top7 = new ArrayList<>();
        // 1. Draw top 7 cards
        for (int i = 0; i < 7; i++) {
            if (!player.getDeck().isEmpty()) {
                top7.add(player.getDeck().poll());
            }
        }

        // 2. Find the Pokemon card with the highest HP
        CardInstance selectedPokemon = null;
        int highestHp = -1;

        for (CardInstance ci : top7) {
            CardDTO def = ci.getCardDefinition();
            if (def.getSupertype() == CardSupertype.POKEMON) {
                int hp = def.getHp() != null ? def.getHp() : 0;
                if (hp > highestHp) {
                    highestHp = hp;
                    selectedPokemon = ci;
                }
            }
        }

        // 3. Put the selected Pokemon into hand
        if (selectedPokemon != null) {
            player.getHand().add(selectedPokemon);
            top7.remove(selectedPokemon);
        }

        // 4. Put the remaining cards back to the deck and shuffle the entire deck
        player.getDeck().addAll(top7);
        List<CardInstance> fullDeck = new ArrayList<>(player.getDeck());
        Collections.shuffle(fullDeck);
        player.getDeck().clear();
        player.getDeck().addAll(fullDeck);
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Great Ball".equalsIgnoreCase(card.getName());
    }
}
