package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DriveOffStrategyTest {

    private final DriveOffStrategy driveOffStrategy = new DriveOffStrategy();

    @Test
    void supports_shouldReturnTrue_forSwellow() {
        CardDTO card = CardDTO.builder().name("Swellow").build();
        assertThat(driveOffStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Greninja").build();
        assertThat(driveOffStrategy.supports(card)).isFalse();
        assertThat(driveOffStrategy.supports(null)).isFalse();
    }

    @Test
    void validate_shouldFail_ifSwellowAlreadyUsedAbilityThisTurn() {
        GameState state = new GameState();
        UUID sourceId = UUID.randomUUID();
        state.getTurnFlags().getUsedAbilityPokemonIds().add(sourceId);

        CardDTO swellowCard = CardDTO.builder().name("Swellow").build();
        ValidationResult result = driveOffStrategy.validate(state, 1L, swellowCard, UUID.randomUUID(), sourceId);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.ALREADY_USED_ABILITY);
    }

    @Test
    void validate_shouldFail_ifOpponentHasNoBench() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        UUID sourceId = UUID.randomUUID();
        CardDTO swellowCard = CardDTO.builder().name("Swellow").build();

        ValidationResult result = driveOffStrategy.validate(state, 1L, swellowCard, null, sourceId);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.INVALID_TARGET);
        assertThat(result.message()).contains("Opponent has no benched Pokémon");
    }

    @Test
    void validate_shouldFail_ifSelectedTargetIdIsNotOnOpponentBench() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        PokemonInPlay opponentBench = new PokemonInPlay();
        opponentBench.setInPlayId(UUID.randomUUID());
        opponent.getBench().add(opponentBench);

        UUID sourceId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID(); // unrelated target
        CardDTO swellowCard = CardDTO.builder().name("Swellow").build();

        ValidationResult result = driveOffStrategy.validate(state, 1L, swellowCard, targetId, sourceId);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.INVALID_TARGET);
        assertThat(result.message()).contains("Selected target Pokemon is not on opponent's bench");
    }

    @Test
    void validate_shouldPass_ifOpponentHasBenchAndValidTarget() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        PokemonInPlay opponentBench = new PokemonInPlay();
        opponentBench.setInPlayId(UUID.randomUUID());
        opponent.getBench().add(opponentBench);

        UUID sourceId = UUID.randomUUID();
        CardDTO swellowCard = CardDTO.builder().name("Swellow").build();

        ValidationResult result = driveOffStrategy.validate(state, 1L, swellowCard, opponentBench.getInPlayId(), sourceId);

        assertThat(result.valid()).isTrue();
    }

    @Test
    void execute_shouldSwitchActiveAndBenchedPokemon_usingTargetId() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        activePokemon.setActive(true);
        opponent.setActivePokemon(activePokemon);

        PokemonInPlay targetPokemon = new PokemonInPlay();
        targetPokemon.setInPlayId(UUID.randomUUID());
        targetPokemon.setActive(false);
        opponent.getBench().add(targetPokemon);

        CardDTO swellowCard = CardDTO.builder().name("Swellow").build();
        UUID sourceId = UUID.randomUUID();

        driveOffStrategy.execute(state, 1L, swellowCard, targetPokemon.getInPlayId(), sourceId);

        assertThat(opponent.getActivePokemon()).isEqualTo(targetPokemon);
        assertThat(targetPokemon.isActive()).isTrue();
        assertThat(opponent.getBench()).containsExactly(activePokemon);
        assertThat(activePokemon.isActive()).isFalse();
        assertThat(state.getTurnFlags().getUsedAbilityPokemonIds()).containsExactly(sourceId);
    }

    @Test
    void execute_shouldSwitchActiveAndBenchedPokemon_defaultingToBenchIndexZero_whenTargetIdIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PlayerState opponent = new PlayerState();
        opponent.setUserId(2L);
        state.setPlayer2State(opponent);

        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        activePokemon.setActive(true);
        opponent.setActivePokemon(activePokemon);

        PokemonInPlay targetPokemon = new PokemonInPlay();
        targetPokemon.setInPlayId(UUID.randomUUID());
        targetPokemon.setActive(false);
        opponent.getBench().add(targetPokemon);

        CardDTO swellowCard = CardDTO.builder().name("Swellow").build();
        UUID sourceId = UUID.randomUUID();

        driveOffStrategy.execute(state, 1L, swellowCard, null, sourceId);

        assertThat(opponent.getActivePokemon()).isEqualTo(targetPokemon);
        assertThat(targetPokemon.isActive()).isTrue();
        assertThat(opponent.getBench()).containsExactly(activePokemon);
        assertThat(activePokemon.isActive()).isFalse();
        assertThat(state.getTurnFlags().getUsedAbilityPokemonIds()).containsExactly(sourceId);
    }
}
