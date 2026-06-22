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

class TeamFlareGruntStrategyTest {

    private final TeamFlareGruntStrategy teamFlareGruntStrategy = new TeamFlareGruntStrategy();

    @Test
    void supports_shouldReturnTrue_forTeamFlareGrunt() {
        CardDTO card = CardDTO.builder().name("Team Flare Grunt").build();
        assertThat(teamFlareGruntStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnTrue_forReclutaDelTeamFlare() {
        CardDTO card = CardDTO.builder().name("Recluta del Team Flare").build();
        assertThat(teamFlareGruntStrategy.supports(card)).isTrue();
    }

    @Test
    void supports_shouldReturnFalse_forOtherCards() {
        CardDTO card = CardDTO.builder().name("Potion").build();
        assertThat(teamFlareGruntStrategy.supports(card)).isFalse();
    }

    @Test
    void execute_shouldDiscardFirstEnergyFromOpponentActivePokemon() {
        GameState state = new GameState();
        
        PlayerState player1 = new PlayerState();
        player1.setUserId(1L);
        state.setPlayer1State(player1);

        PlayerState player2 = new PlayerState(); // Opponent
        player2.setUserId(2L);
        state.setPlayer2State(player2);

        // Setup opponent active Pokemon with 2 energies
        CardDTO pokemonDef = CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).build();
        PokemonInPlay activePokemon = new PokemonInPlay();
        activePokemon.setInPlayId(UUID.randomUUID());
        activePokemon.setBaseCard(new CardInstance(UUID.randomUUID(), pokemonDef));
        
        CardInstance energy1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Lightning Energy").supertype(CardSupertype.ENERGY).build());
        CardInstance energy2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Colorless Energy").supertype(CardSupertype.ENERGY).build());
        activePokemon.getAttachedEnergies().add(energy1);
        activePokemon.getAttachedEnergies().add(energy2);

        player2.setActivePokemon(activePokemon);

        CardDTO gruntCard = CardDTO.builder().name("Team Flare Grunt").build();

        // Player 1 plays Team Flare Grunt
        teamFlareGruntStrategy.execute(state, 1L, gruntCard, null);

        // Opponent Active should only have the 2nd energy left
        assertThat(activePokemon.getAttachedEnergies()).containsExactly(energy2);
        // Opponent discard pile should contain the discarded energy1
        assertThat(player2.getDiscardPile()).containsExactly(energy1);
    }
}
