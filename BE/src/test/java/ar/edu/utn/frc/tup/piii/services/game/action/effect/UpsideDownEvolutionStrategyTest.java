package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UpsideDownEvolutionStrategyTest {

    private final UpsideDownEvolutionStrategy strategy = new UpsideDownEvolutionStrategy();

    @Test
    void supports_shouldReturnTrue_forInkayWithAbility() {
        AbilityDTO ability = AbilityDTO.builder().name("Upside-Down Evolution").build();
        CardDTO card = CardDTO.builder()
                .name("Inkay")
                .abilities(List.of(ability))
                .build();
        assertThat(strategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forInkayWithoutAbility() {
        CardDTO card = CardDTO.builder()
                .name("Inkay")
                .abilities(List.of())
                .build();
        assertThat(strategy.supports(card)).isFalse();

        CardDTO cardNullAbilities = CardDTO.builder()
                .name("Inkay")
                .abilities(null)
                .build();
        assertThat(strategy.supports(cardNullAbilities)).isFalse();
    }

    @Test
    void supports_shouldReturnFalse_forOtherPokemon() {
        CardDTO card = CardDTO.builder()
                .name("Pikachu")
                .build();
        assertThat(strategy.supports(card)).isFalse();
    }

    @Test
    void validate_shouldSucceed_whenInkayIsConfusedAndMalamarIsInDeck() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.setCurrentHp(60);
        player.setActivePokemon(activePokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        ValidationResult result = strategy.validate(state, 1L, baseCard.getCardDefinition(), targetId, null);
        assertThat(result.valid()).isTrue();
    }

    @Test
    void validate_shouldFail_whenInkayIsNotConfused() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.setCurrentHp(60); // Not confused
        player.setActivePokemon(activePokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        ValidationResult result = strategy.validate(state, 1L, baseCard.getCardDefinition(), targetId, null);
        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.INVALID_TARGET);
        assertThat(result.message()).contains("must be Confused");
    }

    @Test
    void validate_shouldFail_whenNoMalamarInDeck() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.setCurrentHp(60);
        player.setActivePokemon(activePokemon);

        // Deck has no Malamar
        CardInstance otherCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Pikachu")
                .supertype(CardSupertype.POKEMON)
                .hp(60)
                .build());
        player.getDeck().push(otherCard);

        ValidationResult result = strategy.validate(state, 1L, baseCard.getCardDefinition(), targetId, null);
        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.DECK_EMPTY);
        assertThat(result.message()).contains("No card that evolves from Inkay");
    }

    @Test
    void validate_shouldFail_whenNoInkayInPlay() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        ValidationResult result = strategy.validate(state, 1L, CardDTO.builder().name("Inkay").build(), UUID.randomUUID(), null);
        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo(RuleViolation.INVALID_TARGET);
        assertThat(result.message()).contains("No Inkay found in play");
    }

    @Test
    void execute_shouldEvolveInkayAndClearConfusedAndShuffleDeck() {
        GameState state = new GameState();
        state.setTurnNumber(3);
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.takeDamage(2); // 20 damage, 40 HP left
        player.setActivePokemon(activePokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        strategy.execute(state, 1L, baseCard.getCardDefinition(), targetId, null);

        // Pre-evolutions must contain Inkay
        assertThat(activePokemon.getPreEvolutions()).containsExactly(baseCard);
        // Base card must be Malamar
        assertThat(activePokemon.getBaseCard()).isEqualTo(evolutionCard);
        // Confused condition is cleared
        assertThat(activePokemon.getConditions()).isEmpty();
        // Preserves damage counters (2 counters = 20 damage), so current HP is 100 - 20 = 80
        assertThat(activePokemon.getDamageCounters()).isEqualTo(2);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(80);
        // Evolved turn is updated
        assertThat(activePokemon.getTurnEnteredPlay()).isEqualTo(3);
        // Evolution card removed from deck
        assertThat(player.getDeck()).isEmpty();
    }

    @Test
    void execute_shouldCallOverloadedExecute_fourParams() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.setCurrentHp(60);
        player.setActivePokemon(activePokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        // Call 4-parameter execute
        strategy.execute(state, 1L, baseCard.getCardDefinition(), targetId);

        assertThat(activePokemon.getBaseCard()).isEqualTo(evolutionCard);
    }

    @Test
    void execute_shouldDoNothing_whenTargetNotInPlay() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        strategy.execute(state, 1L, CardDTO.builder().name("Inkay").build(), targetId, null);
        // No exceptions thrown, returns early
    }

    @Test
    void execute_shouldDoNothing_whenNoMalamarInDeck() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.setCurrentHp(60);
        player.setActivePokemon(activePokemon);

        // Deck has other Pokemon but not Malamar, and one null card definition, and one ENERGY card
        player.getDeck().push(new CardInstance(UUID.randomUUID(), null));
        player.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).build()));
        player.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).hp(60).build()));

        strategy.execute(state, 1L, baseCard.getCardDefinition(), targetId, null);

        // Base card remains Inkay
        assertThat(activePokemon.getBaseCard()).isEqualTo(baseCard);
    }

    @Test
    void execute_shouldEvolveInkayFromBench_whenTargetIdIsProvided() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay benchPokemon = new PokemonInPlay();
        benchPokemon.setInPlayId(targetId);
        benchPokemon.setBaseCard(baseCard);
        benchPokemon.getConditions().add(SpecialCondition.CONFUSED);
        benchPokemon.setCurrentHp(60);
        player.getBench().add(benchPokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        strategy.execute(state, 1L, baseCard.getCardDefinition(), targetId, null);

        assertThat(benchPokemon.getBaseCard()).isEqualTo(evolutionCard);
    }

    @Test
    void execute_shouldEvolveActiveInkay_whenTargetIdIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.setCurrentHp(60);
        player.setActivePokemon(activePokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        strategy.execute(state, 1L, baseCard.getCardDefinition(), null, null);

        assertThat(activePokemon.getBaseCard()).isEqualTo(evolutionCard);
    }

    @Test
    void execute_shouldEvolveBenchInkay_whenTargetIdIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay benchPokemon = new PokemonInPlay();
        benchPokemon.setBaseCard(baseCard);
        benchPokemon.getConditions().add(SpecialCondition.CONFUSED);
        benchPokemon.setCurrentHp(60);
        player.getBench().add(benchPokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        strategy.execute(state, 1L, baseCard.getCardDefinition(), null, null);

        assertThat(benchPokemon.getBaseCard()).isEqualTo(evolutionCard);
    }

    @Test
    void execute_shouldFallbackTo100Hp_whenEvolutionsHpIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.setCurrentHp(60);
        player.setActivePokemon(activePokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(null) // HP is null
                .build());
        player.getDeck().push(evolutionCard);

        strategy.execute(state, 1L, baseCard.getCardDefinition(), targetId, null);

        assertThat(activePokemon.getCurrentHp()).isEqualTo(100);
    }

    @Test
    void execute_shouldInitializePreEvolutionsList_whenNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.getConditions().add(SpecialCondition.CONFUSED);
        activePokemon.setCurrentHp(60);
        activePokemon.setPreEvolutions(null); // Explicitly null
        player.setActivePokemon(activePokemon);

        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player.getDeck().push(evolutionCard);

        strategy.execute(state, 1L, baseCard.getCardDefinition(), targetId, null);

        assertThat(activePokemon.getPreEvolutions()).containsExactly(baseCard);
    }
}

