package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ShuffleHandStrategyTest {

    private final ShuffleHandStrategy shuffleHandStrategy = new ShuffleHandStrategy();

    @Test
    void supports_shouldReturnTrue_forShauna() {
        CardDTO card = CardDTO.builder().name("Shauna").build();
        assertThat(shuffleHandStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldShuffleHandIntoDeckAndDrawFive() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Add 3 cards to hand
        for (int i = 0; i < 3; i++) {
            player.getHand().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Hand " + i).build()));
        }

        // Add 5 cards to deck
        for (int i = 0; i < 5; i++) {
            player.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Deck " + i).build()));
        }

        CardDTO shauna = CardDTO.builder().name("Shauna").build();

        shuffleHandStrategy.execute(state, 1L, shauna, null);

        // Deck had 5 + hand had 3 = 8 cards total.
        // After execute, hand should have 5, deck should have 3.
        assertThat(player.getHand()).hasSize(5);
        assertThat(player.getDeck()).hasSize(3);
    }
}
