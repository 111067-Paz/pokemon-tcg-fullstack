package ar.edu.utn.frc.tup.piii.services.game.victory;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VictoryConditionCheckerTest {

    private VictoryConditionChecker victoryConditionChecker;
    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;

    @BeforeEach
    void setUp() {
        victoryConditionChecker = new VictoryConditionChecker();
        player1 = new PlayerState();
        player1.setUserId(1L);
        player2 = new PlayerState();
        player2.setUserId(2L);

        // Add fake active pokemons so they don't immediately lose by KNOCKOUT_NO_BENCH
        player1.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass"));
        player2.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Charmander", "Fire"));

        // Add some deck cards so they don't lose by DECK_OUT
        player1.getDeck().add(new CardInstance());
        player2.getDeck().add(new CardInstance());

        // Add some prize cards so they don't lose by PRIZES
        player1.getPrizeCards().add(new CardInstance());
        player2.getPrizeCards().add(new CardInstance());

        gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
    }

    @Test
    void check_shouldReturnEmptyWhenNoWinConditionMet() {
        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);
        assertTrue(result.isEmpty());
    }

    @Test
    void check_shouldReturnPrizeWinForPlayer1() {
        player1.getPrizeCards().clear(); // P1 took all prizes
        
        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getWinnerId());
        assertEquals(VictoryType.PRIZES, result.get().getVictoryType());
    }

    @Test
    void check_shouldReturnKnockoutWinForPlayer1WhenPlayer2HasNoPokemon() {
        player2.setActivePokemon(null); // Player 2 has empty bench/active slot
        player2.getBench().clear();

        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getWinnerId());
        assertEquals(VictoryType.KNOCKOUT_NO_BENCH, result.get().getVictoryType());
    }

    @Test
    void check_shouldReturnDeckOutWinForPlayer1WhenPlayer2HasNoCardsInDeck() {
        player2.getDeck().clear(); // Player 2 has no cards in deck

        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getWinnerId());
        assertEquals(VictoryType.DECK_OUT, result.get().getVictoryType());
    }

    @Test
    void check_shouldReturnSuddenDeathWhenBothPlayersWinSimultaneously() {
        player1.getPrizeCards().clear(); // P1 wins via prizes
        // For P2 to win by prizes, P2 also took all prizes:
        player2.getPrizeCards().clear();

        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);

        assertTrue(result.isPresent());
        assertNull(result.get().getWinnerId());
        assertEquals(VictoryType.SUDDEN_DEATH, result.get().getVictoryType());
    }
}
