package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SearchDeckStrategyTest {

    private final SearchDeckStrategy searchDeckStrategy = new SearchDeckStrategy();

    @Test
    void supports_shouldReturnTrue_forProfessorsLetter() {
        CardDTO card = CardDTO.builder().name("Professor's Letter").build();
        assertThat(searchDeckStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(searchDeckStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldFindBasicEnergiesInDeck() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO basicEnergy = CardDTO.builder()
                .name("Water Energy")
                .supertype(CardSupertype.ENERGY)
                .isBasic(true)
                .build();
        CardDTO trainerCard = CardDTO.builder()
                .name("Tierno")
                .supertype(CardSupertype.TRAINER)
                .build();

        player.getDeck().push(new CardInstance(UUID.randomUUID(), trainerCard));
        player.getDeck().push(new CardInstance(UUID.randomUUID(), basicEnergy));
        player.getDeck().push(new CardInstance(UUID.randomUUID(), trainerCard));
        player.getDeck().push(new CardInstance(UUID.randomUUID(), basicEnergy));
        player.getDeck().push(new CardInstance(UUID.randomUUID(), trainerCard));

        CardDTO letterCard = CardDTO.builder().name("Professor's Letter").build();

        searchDeckStrategy.execute(state, 1L, letterCard, null);

        assertThat(player.getHand()).hasSize(2);
        assertThat(player.getDeck()).hasSize(3);
        assertThat(player.getHand().get(0).getCardDefinition().getName()).isEqualTo("Water Energy");
        assertThat(player.getHand().get(1).getCardDefinition().getName()).isEqualTo("Water Energy");
    }
}
