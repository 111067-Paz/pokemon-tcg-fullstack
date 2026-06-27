package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardEffectStrategyResolverTest {

    private final HealStrategy healStrategy = new HealStrategy();
    private final DrawCardsStrategy drawStrategy = new DrawCardsStrategy();
    private final CardEffectStrategyResolver resolver = new CardEffectStrategyResolver(
            List.of(healStrategy, drawStrategy)
    );

    @Test
    void resolve_shouldReturnMatchingStrategy() {
        CardDTO potion = CardDTO.builder().name("Potion").build();
        CardDTO tierno = CardDTO.builder().name("Tierno").build();

        assertThat(resolver.resolve(potion)).isInstanceOf(HealStrategy.class);
        assertThat(resolver.resolve(tierno)).isInstanceOf(DrawCardsStrategy.class);
    }

    @Test
    void resolve_shouldThrowException_whenNoStrategyFound() {
        CardDTO ultraBall = CardDTO.builder().name("Ultra Ball").build();

        assertThatThrownBy(() -> resolver.resolve(ultraBall))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No card effect strategy found for card: Ultra Ball");
    }

    @Test
    void hasStrategyFor_shouldReturnTrueForSupportedCards() {
        CardDTO potion = CardDTO.builder().name("Potion").build();
        CardDTO tierno = CardDTO.builder().name("Tierno").build();

        assertThat(resolver.hasStrategyFor(potion)).isTrue();
        assertThat(resolver.hasStrategyFor(tierno)).isTrue();
    }

    @Test
    void hasStrategyFor_shouldReturnFalseForUnsupportedCardsAndNull() {
        CardDTO ultraBall = CardDTO.builder().name("Ultra Ball").build();

        assertThat(resolver.hasStrategyFor(ultraBall)).isFalse();
        assertThat(resolver.hasStrategyFor(null)).isFalse();
    }
}
