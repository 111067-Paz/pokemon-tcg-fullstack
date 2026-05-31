package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnergyAccelerationStrategyTest {

    private final EnergyAccelerationStrategy energyAccelerationStrategy = new EnergyAccelerationStrategy();

    @Test
    void supports_shouldReturnTrue_forMaxElixir() {
        CardDTO card = CardDTO.builder().name("Max Elixir").build();
        assertThat(energyAccelerationStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldAttachEnergyFromDeckToSelectedPokemonOnBench() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO energyDef = CardDTO.builder()
                .name("Lightning Energy")
                .supertype(CardSupertype.ENERGY)
                .isBasic(true)
                .build();
        player.getDeck().push(new CardInstance(UUID.randomUUID(), energyDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPokemon = new PokemonInPlay();
        targetPokemon.setInPlayId(targetId);
        player.getBench().add(targetPokemon);

        CardDTO elixirCard = CardDTO.builder().name("Max Elixir").build();

        energyAccelerationStrategy.execute(state, 1L, elixirCard, targetId);

        assertThat(player.getDeck()).isEmpty();
        assertThat(targetPokemon.getAttachedEnergies()).hasSize(1);
        assertThat(targetPokemon.getAttachedEnergies().get(0).getCardDefinition().getName()).isEqualTo("Lightning Energy");
    }

    @Test
    void execute_shouldAttachEnergyToActive_whenTargetIdIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO energyDef = CardDTO.builder()
                .name("Lightning Energy")
                .supertype(CardSupertype.ENERGY)
                .isBasic(true)
                .build();
        player.getDeck().push(new CardInstance(UUID.randomUUID(), energyDef));

        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        player.setActivePokemon(activePokemon);

        CardDTO elixirCard = CardDTO.builder().name("Max Elixir").build();

        energyAccelerationStrategy.execute(state, 1L, elixirCard, null);

        assertThat(player.getDeck()).isEmpty();
        assertThat(activePokemon.getAttachedEnergies()).hasSize(1);
    }

    @Test
    void execute_shouldAttachEnergyToActive_whenTargetIdIsActive() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO energyDef = CardDTO.builder()
                .name("Lightning Energy")
                .supertype(CardSupertype.ENERGY)
                .isBasic(true)
                .build();
        player.getDeck().push(new CardInstance(UUID.randomUUID(), energyDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        player.setActivePokemon(activePokemon);

        CardDTO elixirCard = CardDTO.builder().name("Max Elixir").build();

        energyAccelerationStrategy.execute(state, 1L, elixirCard, targetId);

        assertThat(player.getDeck()).isEmpty();
        assertThat(activePokemon.getAttachedEnergies()).hasSize(1);
    }

    @Test
    void execute_shouldThrowException_whenTargetIdNotFound() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO elixirCard = CardDTO.builder().name("Max Elixir").build();

        assertThatThrownBy(() -> energyAccelerationStrategy.execute(state, 1L, elixirCard, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected target Pokemon in play not found.");
    }

    @Test
    void execute_shouldDoNothing_whenDeckIsEmpty() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        player.setActivePokemon(activePokemon);

        CardDTO elixirCard = CardDTO.builder().name("Max Elixir").build();

        energyAccelerationStrategy.execute(state, 1L, elixirCard, null);

        assertThat(player.getDeck()).isEmpty();
        assertThat(activePokemon.getAttachedEnergies()).isEmpty();
    }

    @Test
    void execute_shouldDoNothing_whenTopCardIsNotBasicEnergy() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Put non-energy card on top of deck
        CardDTO nonEnergy = CardDTO.builder()
                .name("Tierno")
                .supertype(CardSupertype.TRAINER)
                .build();
        player.getDeck().push(new CardInstance(UUID.randomUUID(), nonEnergy));

        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        player.setActivePokemon(activePokemon);

        CardDTO elixirCard = CardDTO.builder().name("Max Elixir").build();

        energyAccelerationStrategy.execute(state, 1L, elixirCard, null);

        // Deck should still have the card, no energy attached
        assertThat(player.getDeck()).hasSize(1);
        assertThat(activePokemon.getAttachedEnergies()).isEmpty();
    }
}
