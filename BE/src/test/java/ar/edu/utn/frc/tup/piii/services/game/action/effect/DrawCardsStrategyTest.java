package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DrawCardsStrategyTest {

    private final DrawCardsStrategy drawCardsStrategy = new DrawCardsStrategy();

    @Test
    void supports_shouldReturnTrue_forTierno() {
        CardDTO card = CardDTO.builder().name("Tierno").build();
        assertThat(drawCardsStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(drawCardsStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldDrawThreeCards() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        for (int i = 0; i < 5; i++) {
            CardDTO dummyCard = CardDTO.builder().name("Energy " + i).build();
            player.getDeck().push(new CardInstance(UUID.randomUUID(), dummyCard));
        }

        CardDTO tiernoCard = CardDTO.builder().name("Tierno").build();

        drawCardsStrategy.execute(state, 1L, tiernoCard, null);

        assertThat(player.getHand()).hasSize(3);
        assertThat(player.getDeck()).hasSize(2);
    }
}
