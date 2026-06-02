package ar.edu.utn.frc.tup.piii.services.game.victory;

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
//        victoryConditionChecker = new VictoryConditionChecker();
//        player1 = new PlayerState(1L, 6);
//        player2 = new PlayerState(2L, 6);
//
//        // Add fake active pokemons so they don't immediately lose by KNOCKOUT_NO_BENCH
//        player1.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Bulbasaur", "Grass"));
//        player2.setActivePokemon(new PokemonInPlay(UUID.randomUUID(), 60, false, "Charmander", "Fire"));
//
//        gameState = new GameState(1L, player1, player2);
        player1 = Mockito.mock(PlayerState.class);
        player2 = Mockito.mock(PlayerState.class);
    }

    @Test
    void check_shouldReturnEmptyWhenNoWinConditionMet() {
        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);
        assertTrue(result.isEmpty());
    }

    @Test
    void check_shouldReturnPrizeWinForPlayer1() {
//        player1.setPrizeCards(0); // P1 took all prizes
        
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
//        player2.setDeckCount(0); // Player 2 has no cards in deck

        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getWinnerId());
        assertEquals(VictoryType.DECK_OUT, result.get().getVictoryType());
    }

    @Test
    void check_shouldReturnSuddenDeathWhenBothPlayersWinSimultaneously() {
//        player1.setPrizeCards(0); // P1 wins via prizes
//        // For P2 to win by prizes, P2 also took all prizes:
//        player2.setPrizeCards(0);

        Optional<VictoryResult> result = victoryConditionChecker.check(gameState);

        assertTrue(result.isPresent());
        assertNull(result.get().getWinnerId());
        assertEquals(VictoryType.SUDDEN_DEATH, result.get().getVictoryType());
    }
}
