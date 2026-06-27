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
 * Strategy to handle Evosoda card: Search your deck for a card that evolves from 1 of your Pokémon in play
 * and put it onto that Pokémon.
 */
@Component
public class EvosodaStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        PokemonInPlay target = null;
        if (targetId != null) {
            if (player.getActivePokemon() != null && targetId.equals(player.getActivePokemon().getInPlayId())) {
                target = player.getActivePokemon();
            } else {
                target = player.getBench().stream()
                        .filter(p -> targetId.equals(p.getInPlayId()))
                        .findFirst()
                        .orElse(null);
            }
        }

        if (target != null) {
            // Cannot use on first turn of the game, player's first turn, or on a Pokémon put into play this turn
            boolean isFirstTurn = state.isFirstTurnOfGame() || (state.getTurnNumber() == 2 && playerId.equals(state.getPlayer2State().getUserId()));
            if (isFirstTurn || target.getTurnEnteredPlay() == state.getTurnNumber()) {
                return;
            }

            // Find evolution card in deck
            CardInstance evolutionCard = null;
            String targetName = target.getBaseCard().getCardDefinition().getName();

            for (CardInstance ci : player.getDeck()) {
                CardDTO def = ci.getCardDefinition();
                if (def.getSupertype() == ar.edu.utn.frc.tup.piii.enums.CardSupertype.POKEMON) {
                    String evolvesFrom = def.getEvolvesFrom();
                    if (evolvesFrom != null && evolvesFrom.equalsIgnoreCase(targetName)) {
                        evolutionCard = ci;
                        break;
                    }
                }
            }

            if (evolutionCard != null) {
                player.getDeck().remove(evolutionCard);

                // Perform evolution
                if (target.getPreEvolutions() == null) {
                    target.setPreEvolutions(new ArrayList<>());
                }
                target.getPreEvolutions().add(target.getBaseCard());

                target.setBaseCard(evolutionCard);
                target.getConditions().clear(); // Evolution removes all special conditions
                
                int maxHp = evolutionCard.getCardDefinition().getHp();
                target.setCurrentHp(Math.max(0, maxHp - (target.getDamageCounters() * 10)));
                target.setTurnEnteredPlay(state.getTurnNumber());

                // Shuffle deck
                List<CardInstance> deckList = new ArrayList<>(player.getDeck());
                Collections.shuffle(deckList);
                player.getDeck().clear();
                player.getDeck().addAll(deckList);
            }
        }
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && ("Evosoda".equalsIgnoreCase(card.getName()) || "Malla Evolutiva".equalsIgnoreCase(card.getName()));
    }
}
