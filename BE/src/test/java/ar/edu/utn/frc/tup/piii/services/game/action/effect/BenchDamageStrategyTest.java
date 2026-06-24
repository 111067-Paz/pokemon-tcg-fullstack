package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BenchDamageStrategyTest {

    private final BenchDamageStrategy benchDamageStrategy = new BenchDamageStrategy();

    @Test
    void supports_shouldReturnTrue_forGreninja() {
        CardDTO card = CardDTO.builder().name("Greninja").build();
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

        CardDTO greninjaCard = CardDTO.builder().name("Greninja").build();
        UUID sourceId = UUID.randomUUID();

        benchDamageStrategy.execute(state, 1L, greninjaCard, targetId, sourceId);

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDiscardPile()).hasSize(1);
        assertThat(targetPokemon.getDamageCounters()).isEqualTo(3);
        assertThat(targetPokemon.getCurrentHp()).isEqualTo(60);
        assertThat(state.getTurnFlags().getUsedAbilityPokemonIds()).containsExactly(sourceId);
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

        CardDTO greninjaCard = CardDTO.builder().name("Greninja").build();
        UUID sourceId = UUID.randomUUID();

        benchDamageStrategy.execute(state, 1L, greninjaCard, null, sourceId);

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDiscardPile()).hasSize(1);
        assertThat(activePokemon.getDamageCounters()).isEqualTo(3);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(60);
        assertThat(state.getTurnFlags().getUsedAbilityPokemonIds()).containsExactly(sourceId);
    }

    @Test
    void validate_shouldFail_ifGreninjaAlreadyUsedAbilityThisTurn() {
        GameState state = new GameState();
        UUID sourceId = UUID.randomUUID();
        state.getTurnFlags().getUsedAbilityPokemonIds().add(sourceId);

        CardDTO greninjaCard = CardDTO.builder().name("Greninja").build();
        ValidationResult result = benchDamageStrategy.validate(state, 1L, greninjaCard, UUID.randomUUID(), sourceId);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.ALREADY_USED_ABILITY);
    }

    @Test
    void validate_shouldFail_ifNoWaterEnergyInHand() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID sourceId = UUID.randomUUID();
        CardDTO greninjaCard = CardDTO.builder().name("Greninja").build();

        ValidationResult result = benchDamageStrategy.validate(state, 1L, greninjaCard, UUID.randomUUID(), sourceId);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.INSUFFICIENT_ENERGY);
    }

    @Test
    void validate_shouldPass_ifMultipleGreninjasUseAbilitiesInSameTurn() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        // Add 2 Water Energies to hand
        CardDTO waterDef = CardDTO.builder()
                .name("Water Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.WATER)
                .build();
        player.getHand().add(new CardInstance(UUID.randomUUID(), waterDef));
        player.getHand().add(new CardInstance(UUID.randomUUID(), waterDef));

        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        activePokemon.setCurrentHp(90);
        activePokemon.setDamageCounters(0);
        opponent.setActivePokemon(activePokemon);

        CardDTO greninjaCard = CardDTO.builder().name("Greninja").build();
        UUID sourceId1 = UUID.randomUUID();
        UUID sourceId2 = UUID.randomUUID();

        // Validate Greninja 1 -> should succeed
        ValidationResult result1 = benchDamageStrategy.validate(state, 1L, greninjaCard, activePokemon.getInPlayId(), sourceId1);
        assertThat(result1.valid()).isTrue();

        // Greninja 1 executes
        benchDamageStrategy.execute(state, 1L, greninjaCard, activePokemon.getInPlayId(), sourceId1);

        // Validate Greninja 2 -> should succeed since it is a different instance
        ValidationResult result2 = benchDamageStrategy.validate(state, 1L, greninjaCard, activePokemon.getInPlayId(), sourceId2);
        assertThat(result2.valid()).isTrue();

        // Validate Greninja 1 again -> should fail since it already used its ability
        ValidationResult result1Again = benchDamageStrategy.validate(state, 1L, greninjaCard, activePokemon.getInPlayId(), sourceId1);
        assertThat(result1Again.valid()).isFalse();
    }
}
