package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Resolver that finds the matching CardEffectStrategy for a given card definition at runtime.
 */
@Component
@RequiredArgsConstructor
public class CardEffectStrategyResolver {

    private final List<CardEffectStrategy> strategies;

    /**
     * Resolves the matching strategy.
     *
     * @param card the card to execute the effect for
     * @return the matching CardEffectStrategy
     * @throws IllegalArgumentException if no strategy is registered for the card
     */
    public CardEffectStrategy resolve(CardDTO card) {
        return strategies.stream()
                .filter(strategy -> strategy.supports(card))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No card effect strategy found for card: " + (card != null ? card.getName() : "null")
                ));
    }

    /**
     * Checks if a strategy is registered for the card.
     *
     * @param card the card to check
     * @return true if a strategy exists, false otherwise
     */
    public boolean hasStrategyFor(CardDTO card) {
        if (card == null) {
            return false;
        }
        return strategies.stream()
                .anyMatch(strategy -> strategy.supports(card));
    }
}
