package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BenchDamageStrategyTest {

    private final BenchDamageStrategy benchDamageStrategy = new BenchDamageStrategy();

    @Test
    void supports_shouldReturnTrue_forWaterShuriken() {
        CardDTO card = CardDTO.builder().name("Water Shuriken").build();
        assertThat(benchDamageStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldDiscardWaterEnergyAndDealDamageToSelectedOpponentPokemonOnBench() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        CardDTO waterDef = CardDTO.builder()
                .name("Water Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.WATER)
                .build();
        player.getHand().add(new CardInstance(UUID.randomUUID(), waterDef));

        CardDTO pokemonDef = CardDTO.builder().hp(90).build();
        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPokemon = new PokemonInPlay();
        targetPokemon.setInPlayId(targetId);
        targetPokemon.setCurrentHp(90);
        targetPokemon.setDamageCounters(0);
        opponent.getBench().add(targetPokemon);

        CardDTO shurikenCard = CardDTO.builder().name("Water Shuriken").build();

        benchDamageStrategy.execute(state, 1L, shurikenCard, targetId);

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDiscardPile()).hasSize(1);
        assertThat(targetPokemon.getDamageCounters()).isEqualTo(3);
        assertThat(targetPokemon.getCurrentHp()).isEqualTo(60);
    }

    @Test
    void execute_shouldDiscardWaterEnergyAndDealDamageToOpponentActive_whenTargetIdIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        CardDTO waterDef = CardDTO.builder()
                .name("Water Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.WATER)
                .build();
        player.getHand().add(new CardInstance(UUID.randomUUID(), waterDef));

        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        activePokemon.setCurrentHp(90);
        activePokemon.setDamageCounters(0);
        opponent.setActivePokemon(activePokemon);

        CardDTO shurikenCard = CardDTO.builder().name("Water Shuriken").build();

        benchDamageStrategy.execute(state, 1L, shurikenCard, null);

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDiscardPile()).hasSize(1);
        assertThat(activePokemon.getDamageCounters()).isEqualTo(3);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(60);
    }

    @Test
    void execute_shouldDiscardWaterEnergyAndDealDamageToOpponentActive_whenTargetIdIsActive() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        CardDTO waterDef = CardDTO.builder()
                .name("Water Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.WATER)
                .build();
        player.getHand().add(new CardInstance(UUID.randomUUID(), waterDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setCurrentHp(90);
        activePokemon.setDamageCounters(0);
        opponent.setActivePokemon(activePokemon);

        CardDTO shurikenCard = CardDTO.builder().name("Water Shuriken").build();

        benchDamageStrategy.execute(state, 1L, shurikenCard, targetId);

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDiscardPile()).hasSize(1);
        assertThat(activePokemon.getDamageCounters()).isEqualTo(3);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(60);
    }

    @Test
    void execute_shouldThrowException_whenTargetIdNotFound() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        CardDTO waterDef = CardDTO.builder()
                .name("Water Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.WATER)
                .build();
        player.getHand().add(new CardInstance(UUID.randomUUID(), waterDef));

        CardDTO shurikenCard = CardDTO.builder().name("Water Shuriken").build();

        assertThatThrownBy(() -> benchDamageStrategy.execute(state, 1L, shurikenCard, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected target Pokemon not found in play.");
    }

    @Test
    void execute_shouldThrowException_whenNoWaterEnergyInHand() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO shurikenCard = CardDTO.builder().name("Water Shuriken").build();

        assertThatThrownBy(() -> benchDamageStrategy.execute(state, 1L, shurikenCard, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No Water Energy in hand to pay the cost.");
    }
}
