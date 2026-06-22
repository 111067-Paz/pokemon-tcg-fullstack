package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GreatBallStrategyTest {

    private final GreatBallStrategy greatBallStrategy = new GreatBallStrategy();

    @Test
    void supports_shouldReturnTrue_forGreatBall() {
        CardDTO card = CardDTO.builder().name("Great Ball").build();
        assertThat(greatBallStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(greatBallStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldSelectPokemonWithHighestHpAndPutInHand() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup deck: 7 cards
        // Card 0: Pokemon 50 HP
        CardInstance p50 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).hp(50).build());
        // Card 1: Energy
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Water Energy").supertype(CardSupertype.ENERGY).build());
        // Card 2: Pokemon 90 HP
        CardInstance p90 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Charizard").supertype(CardSupertype.POKEMON).hp(90).build());
        // Card 3: Trainer
        CardInstance trainer = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Potion").supertype(CardSupertype.TRAINER).build());
        // Card 4: Pokemon 70 HP
        CardInstance p70 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bulbasaur").supertype(CardSupertype.POKEMON).hp(70).build());
        // Card 5, 6: Energy
        CardInstance energy2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Grass Energy").supertype(CardSupertype.ENERGY).build());
        CardInstance energy3 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build());

        player.getDeck().add(p50);
        player.getDeck().add(energy);
        player.getDeck().add(p90);
        player.getDeck().add(trainer);
        player.getDeck().add(p70);
        player.getDeck().add(energy2);
        player.getDeck().add(energy3);

        CardDTO greatBall = CardDTO.builder().name("Great Ball").build();

        greatBallStrategy.execute(state, 1L, greatBall, null);

        // Hand should contain Charizard (highest HP: 90)
        assertThat(player.getHand()).containsExactly(p90);
        // Deck should contain the other 6 cards (shuffled)
        assertThat(player.getDeck()).hasSize(6);
        assertThat(player.getDeck()).containsExactlyInAnyOrder(p50, energy, trainer, p70, energy2, energy3);
    }

    @Test
    void execute_shouldDoNothing_whenNoPokemonInTopSeven() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup deck: 7 cards, all Energy
        for (int i = 0; i < 7; i++) {
            CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Energy " + i).supertype(CardSupertype.ENERGY).build());
            player.getDeck().add(energy);
        }

        CardDTO greatBall = CardDTO.builder().name("Great Ball").build();

        greatBallStrategy.execute(state, 1L, greatBall, null);

        // Hand remains empty
        assertThat(player.getHand()).isEmpty();
        // Deck still has all 7 cards (shuffled)
        assertThat(player.getDeck()).hasSize(7);
    }

    @Test
    void execute_shouldWork_whenDeckHasLessThanSevenCards() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Deck has only 2 cards: Pikachu (50 HP) and an Energy
        CardInstance pikachu = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).hp(50).build());
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Energy").supertype(CardSupertype.ENERGY).build());
        player.getDeck().add(pikachu);
        player.getDeck().add(energy);

        CardDTO greatBall = CardDTO.builder().name("Great Ball").build();

        greatBallStrategy.execute(state, 1L, greatBall, null);

        // Hand should contain Pikachu
        assertThat(player.getHand()).containsExactly(pikachu);
        // Deck should contain Energy
        assertThat(player.getDeck()).containsExactly(energy);
    }
}
