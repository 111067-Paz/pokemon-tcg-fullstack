package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MysticalFireStrategyTest {

    private final MysticalFireStrategy mysticalFireStrategy = new MysticalFireStrategy();

    @Test
    void supports_shouldReturnTrue_forDelphox() {
        CardDTO card = CardDTO.builder().name("Delphox").build();
        assertThat(mysticalFireStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Pikachu").build();
        assertThat(mysticalFireStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldDrawCardsUntilHandHasSix() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        for (int i = 0; i < 2; i++) {
            player.getHand().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("HandCard " + i).build()));
        }
        for (int i = 0; i < 10; i++) {
            player.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("DeckCard " + i).build()));
        }

        CardDTO delphoxCard = CardDTO.builder().name("Delphox").build();

        mysticalFireStrategy.execute(state, 1L, delphoxCard, null);

        assertThat(player.getHand()).hasSize(6);
        assertThat(player.getDeck()).hasSize(6);
    }

    @Test
    void execute_shouldStopDrawing_whenDeckRunsOutBeforeReachingSix() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        player.getHand().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("HandCard").build()));
        player.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("DeckCard").build()));

        CardDTO delphoxCard = CardDTO.builder().name("Delphox").build();

        mysticalFireStrategy.execute(state, 1L, delphoxCard, null);

        assertThat(player.getHand()).hasSize(2);
        assertThat(player.getDeck()).isEmpty();
    }

    @Test
    void execute_shouldDoNothing_whenHandAlreadyHasSixOrMoreCards() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        for (int i = 0; i < 7; i++) {
            player.getHand().add(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("HandCard " + i).build()));
        }
        player.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("DeckCard").build()));

        CardDTO delphoxCard = CardDTO.builder().name("Delphox").build();

        mysticalFireStrategy.execute(state, 1L, delphoxCard, null);

        assertThat(player.getHand()).hasSize(7);
        assertThat(player.getDeck()).hasSize(1);
    }
}
