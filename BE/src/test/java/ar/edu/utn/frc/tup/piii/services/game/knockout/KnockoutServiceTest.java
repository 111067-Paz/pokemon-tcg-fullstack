package ar.edu.utn.frc.tup.piii.services.game.knockout;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlayTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class KnockoutServiceTest {

    private KnockoutService knockoutService;
    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;

    @BeforeEach
    void setUp() {
        knockoutService = new KnockoutService();

        player1 = new PlayerState();
        player1.setUserId(1L);

        player2 = new PlayerState();
        player2.setUserId(2L);
        for (int i = 0; i < 6; i++) {
            player1.getPrizeCards().add(new CardInstance());
            player2.getPrizeCards().add(new CardInstance());
        }

        gameState = new GameState();
        gameState.setMatchId(1L);
        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
    }

    @Test
    void checkAndProcessKnockouts_shouldNotKnockoutHealthyPokemon() {
        PokemonInPlay active = PokemonInPlayTestHelper.make(60, false, "Squirtle", "Water");
        player1.setActivePokemon(active);

        knockoutService.checkAndProcessKnockouts(gameState);

        assertNotNull(player1.getActivePokemon());
        assertEquals(6, player2.getPrizeCards().size()); // Opponent keeps 6 prizes
    }

    @Test
    void checkAndProcessKnockouts_shouldKnockoutAndAwardOnePrizeForNormalPokemon() {
        PokemonInPlay active = PokemonInPlayTestHelper.make(60, false, "Squirtle", "Water");
        active.takeDamage(6); // 60 damage -> KO
        player1.setActivePokemon(active);

        knockoutService.checkAndProcessKnockouts(gameState);

        assertNull(player1.getActivePokemon());
        assertEquals(5, player2.getPrizeCards().size()); // Opponent took 1 prize
    }

    @Test
    void checkAndProcessKnockouts_shouldKnockoutAndAwardTwoPrizesForExPokemon() {
        PokemonInPlay active = PokemonInPlayTestHelper.make(180, true, "Mewtwo-EX", "Psychic");
        active.takeDamage(18); // 180 damage -> KO
        player1.setActivePokemon(active);

        knockoutService.checkAndProcessKnockouts(gameState);

        assertNull(player1.getActivePokemon());
        assertEquals(4, player2.getPrizeCards().size()); // Opponent took 2 prizes
    }

    @Test
    void checkAndProcessKnockouts_shouldKnockoutBenchedPokemonAndAwardPrize() {
        PokemonInPlay benched = PokemonInPlayTestHelper.make(50, false, "Weedle", "Grass");
        benched.takeDamage(5); // 50 damage -> KO
        player1.getBench().add(benched);

        knockoutService.checkAndProcessKnockouts(gameState);

        assertTrue(player1.getBench().isEmpty());
        assertEquals(5, player2.getPrizeCards().size()); // Opponent took 1 prize
    }

    @Test
    void checkAndProcessKnockouts_shouldNotAutoPromoteBenchedPokemonWhenActiveIsKnockedOut() {
        PokemonInPlay active = PokemonInPlayTestHelper.make(60, false, "Squirtle", "Water");
        active.takeDamage(6); // KO
        player1.setActivePokemon(active);

        PokemonInPlay benched = PokemonInPlayTestHelper.make(70, false, "Bulbasaur", "Grass");
        player1.getBench().add(benched);

        knockoutService.checkAndProcessKnockouts(gameState);

        assertNull(player1.getActivePokemon());
        assertEquals(1, player1.getBench().size());
        assertEquals("Bulbasaur", player1.getBench().get(0).getBaseCard().getCardDefinition().getName());
        
        // Squirtle should be in the discard pile
        assertEquals(1, player1.getDiscardPile().size());
        assertEquals("Squirtle", player1.getDiscardPile().get(0).getCardDefinition().getName());
    }
}
