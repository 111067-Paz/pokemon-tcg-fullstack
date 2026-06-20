package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MuscleBandStrategyTest {

    private final MuscleBandStrategy muscleBandStrategy = new MuscleBandStrategy();

    @Test
    void supports_shouldReturnTrue_forMuscleBand() {
        CardDTO card = CardDTO.builder().name("Muscle Band").build();
        assertThat(muscleBandStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(muscleBandStrategy.supports(card)).isFalse();
    }
}
