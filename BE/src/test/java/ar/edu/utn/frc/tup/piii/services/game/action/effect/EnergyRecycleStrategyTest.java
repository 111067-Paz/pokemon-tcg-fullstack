package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EnergyRecycleStrategyTest {

    private final EnergyRecycleStrategy energyRecycleStrategy = new EnergyRecycleStrategy();

    @Test
    void supports_shouldReturnTrue_forEnergyRetrieval() {
        CardDTO card = CardDTO.builder().name("Energy Retrieval").build();
        assertThat(energyRecycleStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldRetrieveBasicEnergiesFromDiscard() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO basicEnergy = CardDTO.builder()
                .name("Fire Energy")
                .supertype(CardSupertype.ENERGY)
                .isBasic(true)
                .build();
        CardDTO trainerCard = CardDTO.builder()
                .name("Tierno")
                .supertype(CardSupertype.TRAINER)
                .build();

        player.getDiscardPile().add(new CardInstance(UUID.randomUUID(), trainerCard));
        player.getDiscardPile().add(new CardInstance(UUID.randomUUID(), basicEnergy));
        player.getDiscardPile().add(new CardInstance(UUID.randomUUID(), basicEnergy));

        CardDTO retrievalCard = CardDTO.builder().name("Energy Retrieval").build();

        energyRecycleStrategy.execute(state, 1L, retrievalCard, null);

        assertThat(player.getHand()).hasSize(2);
        assertThat(player.getDiscardPile()).hasSize(1);
    }
}
