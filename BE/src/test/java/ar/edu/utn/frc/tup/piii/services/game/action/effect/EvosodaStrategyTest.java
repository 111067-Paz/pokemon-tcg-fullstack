package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EvosodaStrategyTest {

    private final EvosodaStrategy evosodaStrategy = new EvosodaStrategy();

    @Test
    void supports_shouldReturnTrue_forEvosoda() {
        CardDTO card = CardDTO.builder().name("Evosoda").build();
        assertThat(evosodaStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnTrue_forMallaEvolutiva() {
        CardDTO card = CardDTO.builder().name("Malla Evolutiva").build();
        assertThat(evosodaStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldEvolveTargetPokemon_whenValidEvolutionIsInDeck() {
        GameState state = new GameState();
        state.setFirstTurnOfGame(false);
        state.setTurnNumber(2);

        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup active basic Pokemon (Pikachu) in play
        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).hp(60).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        activePokemon.setTurnEnteredPlay(1); // entered last turn
        activePokemon.getConditions().add(SpecialCondition.BURNED);
        activePokemon.setCurrentHp(60);
        player.setActivePokemon(activePokemon);

        // Setup deck: containing Raichu which evolves from Pikachu
        CardInstance evolutionCard = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Pikachu")
                .hp(90)
                .build());
        player.getDeck().push(evolutionCard);

        CardDTO evosodaCard = CardDTO.builder().name("Evosoda").build();

        evosodaStrategy.execute(state, 1L, evosodaCard, targetId);

        // Pikachu should be in preEvolutions list
        assertThat(activePokemon.getPreEvolutions()).containsExactly(baseCard);
        // Base card is now Raichu
        assertThat(activePokemon.getBaseCard()).isEqualTo(evolutionCard);
        // Burned condition must be cured/cleared
        assertThat(activePokemon.getConditions()).isEmpty();
        // HP updated to Raichu max (90)
        assertThat(activePokemon.getCurrentHp()).isEqualTo(90);
        // Deck should now be empty (Raichu removed)
        assertThat(player.getDeck()).isEmpty();
    }
}
