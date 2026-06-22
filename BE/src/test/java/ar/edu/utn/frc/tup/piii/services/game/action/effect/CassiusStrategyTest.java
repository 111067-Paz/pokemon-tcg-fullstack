package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CassiusStrategyTest {

    private final CassiusStrategy cassiusStrategy = new CassiusStrategy();

    @Test
    void supports_shouldReturnTrue_forCassius() {
        CardDTO card = CardDTO.builder().name("Cassius").build();
        assertThat(cassiusStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnTrue_forCasio() {
        CardDTO card = CardDTO.builder().name("Casio").build();
        assertThat(cassiusStrategy.supports(card)).isTrue();
    }

    @Test
    void execute_shouldShufflePokemonAndAllAttachedCardsToDeck() {
        GameState state = new GameState();
        PlayerState player = new PlayerState();
        player.setUserId(1L);
        state.setPlayer1State(player);
        state.setPlayer2State(new PlayerState());

        // Setup active Pokemon in play (Raichu evolved from Pikachu)
        UUID targetId = UUID.randomUUID();
        CardInstance baseCard = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Raichu").supertype(CardSupertype.POKEMON).build());
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(targetId);
        activePokemon.setBaseCard(baseCard);
        
        // Stack pre-evolution Pikachu
        CardInstance preEvolution = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).build());
        activePokemon.setPreEvolutions(new ArrayList<>());
        activePokemon.getPreEvolutions().add(preEvolution);

        // Attach energy
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Lightning Energy").supertype(CardSupertype.ENERGY).build());
        activePokemon.getAttachedEnergies().add(energy);

        // Attach tool
        CardInstance tool = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Muscle Band").supertype(CardSupertype.TRAINER).build());
        activePokemon.setAttachedTool(tool);

        player.setActivePokemon(activePokemon);

        CardDTO cassiusCard = CardDTO.builder().name("Cassius").build();

        cassiusStrategy.execute(state, 1L, cassiusCard, targetId);

        // Active Pokemon slot should now be null
        assertThat(player.getActivePokemon()).isNull();
        // Deck should contain all 4 cards (Raichu, Pikachu, Energy, Muscle Band)
        assertThat(player.getDeck()).hasSize(4);
        assertThat(player.getDeck()).containsExactlyInAnyOrder(baseCard, preEvolution, energy, tool);
    }
}
