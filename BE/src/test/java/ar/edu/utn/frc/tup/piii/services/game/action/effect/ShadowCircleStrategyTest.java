package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ShadowCircleStrategyTest {

    private final ShadowCircleStrategy shadowCircleStrategy = new ShadowCircleStrategy();

    @Test
    void supports_shouldReturnTrue_forShadowCircle() {
        CardDTO card = CardDTO.builder().name("Shadow Circle").build();
        assertThat(shadowCircleStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(shadowCircleStrategy.supports(card)).isFalse();
    }
}
