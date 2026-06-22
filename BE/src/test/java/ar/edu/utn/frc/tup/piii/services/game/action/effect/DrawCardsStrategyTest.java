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
    void supports_shouldReturnTrue_forProfessorSycamore() {
        CardDTO card = CardDTO.builder().name("Professor Sycamore").build();
        assertThat(drawCardsStrategy.supports(card)).isTrue();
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

    @Test
    void execute_shouldDiscardHandAndDrawSevenCards_forProfessorSycamore() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup hand
        CardInstance handCard1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("HandCard1").build());
        CardInstance handCard2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("HandCard2").build());
        player.getHand().add(handCard1);
        player.getHand().add(handCard2);

        // Setup deck (10 cards)
        for (int i = 0; i < 10; i++) {
            CardDTO dummyCard = CardDTO.builder().name("DeckCard " + i).build();
            player.getDeck().push(new CardInstance(UUID.randomUUID(), dummyCard));
        }

        CardDTO sycamoreCard = CardDTO.builder().name("Professor Sycamore").build();

        drawCardsStrategy.execute(state, 1L, sycamoreCard, null);

        // Hand should have 7 drawn cards
        assertThat(player.getHand()).hasSize(7);
        // Deck should have 3 remaining cards (10 - 7)
        assertThat(player.getDeck()).hasSize(3);
        // Hand cards should be in the discard pile
        assertThat(player.getDiscardPile()).containsExactlyInAnyOrder(handCard1, handCard2);
    }
}
