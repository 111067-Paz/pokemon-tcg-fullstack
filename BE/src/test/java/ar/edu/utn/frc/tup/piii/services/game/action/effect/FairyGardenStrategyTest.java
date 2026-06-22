package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FairyGardenStrategyTest {

    private final FairyGardenStrategy fairyGardenStrategy = new FairyGardenStrategy();

    @Test
    void supports_shouldReturnTrue_forFairyGarden() {
        CardDTO card = CardDTO.builder().name("Fairy Garden").build();
        assertThat(fairyGardenStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(fairyGardenStrategy.supports(card)).isFalse();
    }
}
