package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Random;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RollerSkatesStrategyTest {

    private RollerSkatesStrategy rollerSkatesStrategy;
    private Random mockRandom;

    @BeforeEach
    void setUp() throws Exception {
        rollerSkatesStrategy = new RollerSkatesStrategy();
        mockRandom = mock(Random.class);
        
        Field randomField = RollerSkatesStrategy.class.getDeclaredField("random");
        randomField.setAccessible(true);
        randomField.set(rollerSkatesStrategy, mockRandom);
    }

    @Test
    void supports_shouldReturnTrue_forRollerSkates() {
        CardDTO card = CardDTO.builder().name("Roller Skates").build();
        assertThat(rollerSkatesStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(rollerSkatesStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldDrawThreeCards_whenCoinFlipIsHeads() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup deck (5 cards)
        for (int i = 0; i < 5; i++) {
            CardDTO dummyCard = CardDTO.builder().name("Energy " + i).build();
            player.getDeck().push(new CardInstance(UUID.randomUUID(), dummyCard));
        }

        // Mock coin flip to be heads (true)
        when(mockRandom.nextBoolean()).thenReturn(true);

        rollerSkatesStrategy.execute(state, 1L, CardDTO.builder().name("Roller Skates").build(), null);

        // Hand should have 3 drawn cards
        assertThat(player.getHand()).hasSize(3);
        assertThat(player.getDeck()).hasSize(2);
    }

    @Test
    void execute_shouldDrawNoCards_whenCoinFlipIsTails() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup deck (5 cards)
        for (int i = 0; i < 5; i++) {
            CardDTO dummyCard = CardDTO.builder().name("Energy " + i).build();
            player.getDeck().push(new CardInstance(UUID.randomUUID(), dummyCard));
        }

        // Mock coin flip to be tails (false)
        when(mockRandom.nextBoolean()).thenReturn(false);

        rollerSkatesStrategy.execute(state, 1L, CardDTO.builder().name("Roller Skates").build(), null);

        // Hand should have 0 drawn cards
        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDeck()).hasSize(5);
    }
}
