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

class EnergyAccelerationStrategyTest {

    private final EnergyAccelerationStrategy energyAccelerationStrategy = new EnergyAccelerationStrategy();

    @Test
    void supports_shouldReturnTrue_forMaxElixir() {
        CardDTO card = CardDTO.builder().name("Max Elixir").build();
        assertThat(energyAccelerationStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldAttachEnergyFromDeckToSelectedPokemon() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // 1. Put basic energy card on top of deck
        CardDTO energyDef = CardDTO.builder()
                .name("Lightning Energy")
                .supertype(CardSupertype.ENERGY)
                .isBasic(true)
                .build();
        player.getDeck().push(new CardInstance(UUID.randomUUID(), energyDef));

        // 2. Add Pokemon in play (bench)
        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPokemon = new PokemonInPlay();
        targetPokemon.setInPlayId(targetId);
        player.getBench().add(targetPokemon);

        CardDTO elixirCard = CardDTO.builder().name("Max Elixir").build();

        energyAccelerationStrategy.execute(state, 1L, elixirCard, targetId);

        // Deck should be empty, energy should be attached to Pokemon
        assertThat(player.getDeck()).isEmpty();
        assertThat(targetPokemon.getAttachedEnergies()).hasSize(1);
        assertThat(targetPokemon.getAttachedEnergies().get(0).getCardDefinition().getName()).isEqualTo("Lightning Energy");
    }
}
