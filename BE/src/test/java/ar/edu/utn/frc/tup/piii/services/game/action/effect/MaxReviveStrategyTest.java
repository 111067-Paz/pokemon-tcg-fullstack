package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MaxReviveStrategyTest {

    private final MaxReviveStrategy maxReviveStrategy = new MaxReviveStrategy();

    @Test
    void supports_shouldReturnTrue_forMaxRevive() {
        CardDTO card = CardDTO.builder().name("Max Revive").build();
        assertThat(maxReviveStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(maxReviveStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldMoveTargetPokemonToTopOfDeck_whenTargetIdIsProvided() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup discard pile: a Pokemon and an Energy
        UUID pokemonId = UUID.randomUUID();
        CardDTO pokemonDef = CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).build();
        CardInstance pokemonInstance = new CardInstance(pokemonId, pokemonDef);
        
        CardDTO energyDef = CardDTO.builder().name("Lightning Energy").supertype(CardSupertype.ENERGY).build();
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), energyDef);

        player.getDiscardPile().add(energyInstance);
        player.getDiscardPile().add(pokemonInstance);

        // Setup deck
        CardInstance deckTopCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("DeckTop").build());
        player.getDeck().addFirst(deckTopCard);

        CardDTO maxReviveCard = CardDTO.builder().name("Max Revive").build();

        // Execute with targetId = pokemonId
        maxReviveStrategy.execute(state, 1L, maxReviveCard, pokemonId);

        // Pikachu should be removed from discard pile and put on top of the deck
        assertThat(player.getDiscardPile()).containsExactly(energyInstance);
        assertThat(player.getDeck()).hasSize(2);
        assertThat(player.getDeck().peekFirst()).isEqualTo(pokemonInstance);
    }

    @Test
    void execute_shouldMoveFirstPokemonToTopOfDeck_whenTargetIdIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup discard pile: an Energy, then a Pokemon (Pikachu), then another Pokemon (Charmander)
        CardDTO energyDef = CardDTO.builder().name("Lightning Energy").supertype(CardSupertype.ENERGY).build();
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), energyDef);

        CardDTO pikachuDef = CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).build();
        CardInstance pikachuInstance = new CardInstance(UUID.randomUUID(), pikachuDef);

        CardDTO charmanderDef = CardDTO.builder().name("Charmander").supertype(CardSupertype.POKEMON).build();
        CardInstance charmanderInstance = new CardInstance(UUID.randomUUID(), charmanderDef);

        player.getDiscardPile().add(energyInstance);
        player.getDiscardPile().add(pikachuInstance);
        player.getDiscardPile().add(charmanderInstance);

        CardDTO maxReviveCard = CardDTO.builder().name("Max Revive").build();

        // Execute with targetId = null
        maxReviveStrategy.execute(state, 1L, maxReviveCard, null);

        // The first Pokemon (Pikachu) in the discard pile should be put on top of the deck
        assertThat(player.getDiscardPile()).containsExactly(energyInstance, charmanderInstance);
        assertThat(player.getDeck().peekFirst()).isEqualTo(pikachuInstance);
    }

    @Test
    void execute_shouldDoNothing_whenNoPokemonInDiscardPile() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup discard pile: only Energy
        CardDTO energyDef = CardDTO.builder().name("Lightning Energy").supertype(CardSupertype.ENERGY).build();
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), energyDef);
        player.getDiscardPile().add(energyInstance);

        CardDTO maxReviveCard = CardDTO.builder().name("Max Revive").build();

        maxReviveStrategy.execute(state, 1L, maxReviveCard, null);

        // Discard pile remains the same, deck is still empty
        assertThat(player.getDiscardPile()).containsExactly(energyInstance);
        assertThat(player.getDeck()).isEmpty();
    }
}
