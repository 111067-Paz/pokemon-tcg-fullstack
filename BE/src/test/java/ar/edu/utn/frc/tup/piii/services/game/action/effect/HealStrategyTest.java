package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HealStrategyTest {

    private final HealStrategy healStrategy = new HealStrategy();

    @Test
    void supports_shouldReturnTrue_forPotion() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(healStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Tierno").build();
        assertThat(healStrategy.supports(card)).isFalse();
        assertThat(healStrategy.supports(null)).isFalse();
    }

    @Test
    void execute_shouldHealActivePokemonDamage_whenTargetIdIsActive() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO pokemonDef = CardDTO.builder().hp(60).build();
        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), pokemonDef);
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.setCurrentHp(30);
        activePokemon.setDamageCounters(3); // 30 damage
        player.setActivePokemon(activePokemon);

        CardDTO potionCard = CardDTO.builder().name("Potion").build();

        healStrategy.execute(state, 1L, potionCard, targetId);

        assertThat(activePokemon.getDamageCounters()).isEqualTo(0);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(60);
    }

    @Test
    void execute_shouldHealActivePokemon_whenTargetIdIsNull() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO pokemonDef = CardDTO.builder().hp(60).build();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), pokemonDef);
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        activePokemon.setBaseCard(baseCard);
        activePokemon.setCurrentHp(30);
        activePokemon.setDamageCounters(3); // 30 damage
        player.setActivePokemon(activePokemon);

        CardDTO potionCard = CardDTO.builder().name("Potion").build();

        healStrategy.execute(state, 1L, potionCard, null);

        assertThat(activePokemon.getDamageCounters()).isEqualTo(0);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(60);
    }

    @Test
    void execute_shouldHealBenchPokemon_whenTargetIdIsOnBench() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO pokemonDef = CardDTO.builder().hp(90).build();
        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), pokemonDef);
        PokemonInPlay benchPokemon = new PokemonInPlay();
        benchPokemon.setInPlayId(targetId);
        benchPokemon.setBaseCard(baseCard);
        benchPokemon.setCurrentHp(40);
        benchPokemon.setDamageCounters(5); // 50 damage
        player.getBench().add(benchPokemon);

        CardDTO potionCard = CardDTO.builder().name("Potion").build();

        healStrategy.execute(state, 1L, potionCard, targetId);

        assertThat(benchPokemon.getDamageCounters()).isEqualTo(2); // 50 - 30 = 20 (2 damage counters)
        assertThat(benchPokemon.getCurrentHp()).isEqualTo(70);
    }

    @Test
    void execute_shouldDoNothing_whenTargetIdNotFound() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO potionCard = CardDTO.builder().name("Potion").build();

        // Should not throw exception
        healStrategy.execute(state, 1L, potionCard, UUID.randomUUID());
    }

    @Test
    void supports_shouldReturnTrue_forSuperPotion() {
        CardDTO card = CardDTO.builder().name("Super Potion").build();
        assertThat(healStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldDoNothing_whenTargetHasNoDamage() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO pokemonDef = CardDTO.builder().hp(60).build();
        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), pokemonDef);
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.setCurrentHp(60);
        activePokemon.setDamageCounters(0);
        player.setActivePokemon(activePokemon);

        CardDTO potionCard = CardDTO.builder().name("Potion").build();

        healStrategy.execute(state, 1L, potionCard, targetId);

        assertThat(activePokemon.getDamageCounters()).isEqualTo(0);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(60);
    }

    @Test
    void execute_shouldHeal60AndDiscardEnergy_forSuperPotion() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO pokemonDef = CardDTO.builder().hp(100).build();
        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), pokemonDef);
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.setCurrentHp(30);
        activePokemon.setDamageCounters(7); // 70 damage
        
        // Attach an energy card to discard
        CardInstance energyCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Water Energy").build());
        activePokemon.getAttachedEnergies().add(energyCard);
        
        player.setActivePokemon(activePokemon);

        CardDTO superPotionCard = CardDTO.builder().name("Super Potion").build();

        healStrategy.execute(state, 1L, superPotionCard, targetId);

        // 70 - 60 = 10 damage (1 counter), HP should be 90 (30 + 60)
        assertThat(activePokemon.getDamageCounters()).isEqualTo(1);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(90);
        
        // Energy should be discarded
        assertThat(activePokemon.getAttachedEnergies()).isEmpty();
        assertThat(player.getDiscardPile()).containsExactly(energyCard);
    }

    @Test
    void execute_shouldHeal60ButNotDiscardEnergy_whenNoEnergyAttached_forSuperPotion() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        CardDTO pokemonDef = CardDTO.builder().hp(100).build();
        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), pokemonDef);
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.setCurrentHp(30);
        activePokemon.setDamageCounters(7); // 70 damage
        player.setActivePokemon(activePokemon);

        CardDTO superPotionCard = CardDTO.builder().name("Super Potion").build();

        healStrategy.execute(state, 1L, superPotionCard, targetId);

        assertThat(activePokemon.getDamageCounters()).isEqualTo(1);
        assertThat(activePokemon.getCurrentHp()).isEqualTo(90);
        assertThat(activePokemon.getAttachedEnergies()).isEmpty();
        assertThat(player.getDiscardPile()).isEmpty();
    }
}
