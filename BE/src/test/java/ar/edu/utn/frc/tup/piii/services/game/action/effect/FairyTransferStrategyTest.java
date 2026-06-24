package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FairyTransferStrategyTest {

    private final FairyTransferStrategy strategy = new FairyTransferStrategy();

    @Test
    void supports_shouldReturnTrue_forAromatisse() {
        CardDTO card = CardDTO.builder().name("Aromatisse").build();
        assertThat(strategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Pikachu").build();
        assertThat(strategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldMoveFairyEnergyFromSourceToTarget() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        PokemonInPlay source = new PokemonInPlay();
        source.setInPlayId(UUID.randomUUID());
        
        PokemonInPlay target = new PokemonInPlay();
        target.setInPlayId(UUID.randomUUID());

        player.setActivePokemon(source);
        player.getBench().add(target);

        CardDTO fairyEnergyCard = CardDTO.builder()
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.FAIRY)
                .build();
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), fairyEnergyCard);
        source.getAttachedEnergies().add(energyInstance);

        CardDTO aromatisseCard = CardDTO.builder().name("Aromatisse").build();

        strategy.execute(state, 1L, aromatisseCard, target.getInPlayId(), source.getInPlayId());

        assertThat(source.getAttachedEnergies()).isEmpty();
        assertThat(target.getAttachedEnergies()).containsExactly(energyInstance);
    }

    @Test
    void execute_shouldNotMoveEnergy_whenNoFairyEnergyIsAttachedToSource() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        PokemonInPlay source = new PokemonInPlay();
        source.setInPlayId(UUID.randomUUID());
        
        PokemonInPlay target = new PokemonInPlay();
        target.setInPlayId(UUID.randomUUID());

        player.setActivePokemon(source);
        player.getBench().add(target);

        CardDTO waterEnergyCard = CardDTO.builder()
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.WATER)
                .build();
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), waterEnergyCard);
        source.getAttachedEnergies().add(energyInstance);

        CardDTO aromatisseCard = CardDTO.builder().name("Aromatisse").build();

        strategy.execute(state, 1L, aromatisseCard, target.getInPlayId(), source.getInPlayId());

        assertThat(source.getAttachedEnergies()).containsExactly(energyInstance);
        assertThat(target.getAttachedEnergies()).isEmpty();
    }

    @Test
    void execute_shouldDoNothing_whenSourceOrTargetIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PokemonInPlay source = new PokemonInPlay();
        source.setInPlayId(UUID.randomUUID());
        player.setActivePokemon(source);

        CardDTO fairyEnergyCard = CardDTO.builder()
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.FAIRY)
                .build();
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), fairyEnergyCard);
        source.getAttachedEnergies().add(energyInstance);

        CardDTO aromatisseCard = CardDTO.builder().name("Aromatisse").build();

        strategy.execute(state, 1L, aromatisseCard, null, source.getInPlayId());

        assertThat(source.getAttachedEnergies()).containsExactly(energyInstance);
    }

    @Test
    void execute_singleTarget_shouldDoNothing() {
        GameState state = new GameState();
        CardDTO card = CardDTO.builder().name("Aromatisse").build();
        // Should not throw or do anything
        strategy.execute(state, 1L, card, UUID.randomUUID());
    }

    @Test
    void isTurnLimitBypassed_shouldReturnTrue() {
        assertThat(strategy.isTurnLimitBypassed()).isTrue();
    }

    @Test
    void validate_shouldReturnOk_whenValid() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PokemonInPlay source = new PokemonInPlay();
        source.setInPlayId(UUID.randomUUID());
        CardDTO fairyEnergy = CardDTO.builder().supertype(CardSupertype.ENERGY).energyType(EnergyType.FAIRY).build();
        source.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), fairyEnergy));
        player.setActivePokemon(source);

        PokemonInPlay target = new PokemonInPlay();
        target.setInPlayId(UUID.randomUUID());
        player.getBench().add(target);

        ValidationResult result = strategy.validate(state, 1L, null, target.getInPlayId(), source.getInPlayId());
        assertThat(result.valid()).isTrue();
    }

    @Test
    void validate_shouldReturnFail_whenMissingTargets() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        ValidationResult result1 = strategy.validate(state, 1L, null, null, UUID.randomUUID());
        assertThat(result1.valid()).isFalse();
        assertThat(result1.errorCode()).isEqualTo(RuleViolation.WRONG_PHASE);

        ValidationResult result2 = strategy.validate(state, 1L, null, UUID.randomUUID(), null);
        assertThat(result2.valid()).isFalse();
        assertThat(result2.errorCode()).isEqualTo(RuleViolation.WRONG_PHASE);
    }

    @Test
    void validate_shouldReturnFail_whenPokemonNotInPlay() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        ValidationResult result = strategy.validate(state, 1L, null, UUID.randomUUID(), UUID.randomUUID());
        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.WRONG_PHASE);
    }

    @Test
    void validate_shouldReturnFail_whenNoFairyEnergy() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);

        PokemonInPlay source = new PokemonInPlay();
        source.setInPlayId(UUID.randomUUID());
        player.setActivePokemon(source);

        PokemonInPlay target = new PokemonInPlay();
        target.setInPlayId(UUID.randomUUID());
        player.getBench().add(target);

        ValidationResult result = strategy.validate(state, 1L, null, target.getInPlayId(), source.getInPlayId());
        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.INSUFFICIENT_ENERGY);
    }

    @Test
    void cardEffectStrategy_defaultMethods_coverage() {
        CardEffectStrategy dummy = new CardEffectStrategy() {
            @Override
            public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {}

            @Override
            public boolean supports(CardDTO card) {
                return false;
            }
        };

        // Coverage of default execute method
        dummy.execute(new GameState(), 1L, null, null, null);

        // Coverage of default validate method
        ValidationResult valRes = dummy.validate(new GameState(), 1L, null, null, null);
        assertThat(valRes.valid()).isTrue();

        // Coverage of default isTurnLimitBypassed method
        assertThat(dummy.isTurnLimitBypassed()).isFalse();
    }
}
