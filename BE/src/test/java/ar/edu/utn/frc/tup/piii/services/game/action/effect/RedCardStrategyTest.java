package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RedCardStrategyTest {

    private final RedCardStrategy redCardStrategy = new RedCardStrategy();

    @Test
    void supports_shouldReturnTrue_forRedCard() {
        CardDTO card = CardDTO.builder().name("Red Card").build();
        assertThat(redCardStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(redCardStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldShuffleOpponentHandIntoDeckAndDrawFour() {
        GameState state = new GameState();
        
        PlayerState player1 = new PlayerState();
        player1.setUserId(1L);
        state.setPlayer1State(player1);
        
        PlayerState player2 = new PlayerState(); // Opponent
        player2.setUserId(2L);
        state.setPlayer2State(player2);

        // Setup player2 hand (3 cards)
        CardInstance handCard1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("OpponentHand1").build());
        CardInstance handCard2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("OpponentHand2").build());
        CardInstance handCard3 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("OpponentHand3").build());
        player2.getHand().add(handCard1);
        player2.getHand().add(handCard2);
        player2.getHand().add(handCard3);

        // Setup player2 deck (6 cards)
        for (int i = 0; i < 6; i++) {
            CardDTO dummyCard = CardDTO.builder().name("OpponentDeck " + i).build();
            player2.getDeck().push(new CardInstance(UUID.randomUUID(), dummyCard));
        }

        CardDTO redCard = CardDTO.builder().name("Red Card").build();

        // Player 1 plays Red Card targeting Player 2 (opponent)
        redCardStrategy.execute(state, 1L, redCard, null);

        // Player 2 hand should now have 4 cards
        assertThat(player2.getHand()).hasSize(4);
        // Player 2 deck size should be: 3 (original hand) + 6 (original deck) - 4 (drawn) = 5
        assertThat(player2.getDeck()).hasSize(5);

        // Verify the original hand cards are not in player2's hand (they were shuffled back)
        // (Though by chance one could be drawn back, they were added to deck and deck shuffled).
        // Let's assert player2's total cards are still 9.
        int totalCards = player2.getHand().size() + player2.getDeck().size();
        assertThat(totalCards).isEqualTo(9);
    }
}
