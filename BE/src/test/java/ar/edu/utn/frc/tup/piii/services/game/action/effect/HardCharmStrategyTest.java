package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HardCharmStrategyTest {

    private final HardCharmStrategy hardCharmStrategy = new HardCharmStrategy();

    @Test
    void supports_shouldReturnTrue_forHardCharm() {
        CardDTO card = CardDTO.builder().name("Hard Charm").build();
        assertThat(hardCharmStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(hardCharmStrategy.supports(card)).isFalse();
    }
}
