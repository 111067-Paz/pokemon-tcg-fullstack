//package ar.edu.utn.frc.tup.piii.services.game.knockout;
//
//import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
//import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;
//import ar.edu.utn.frc.tup.piii.services.game.model.PokemonInPlay;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//
//import java.util.UUID;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//class KnockoutServiceTest {
//
//    private KnockoutService knockoutService;
//    private GameState gameState;
//    private PlayerState player1;
//    private PlayerState player2;
//
//    @BeforeEach
//    void setUp() {
//        knockoutService = new KnockoutService();
//
//        player1 = new PlayerState(1L, 6);
//        player2 = new PlayerState(2L, 6);
//        gameState = new GameState(1L, player1, player2);
//    }
//
//    @Test
//    void checkAndProcessKnockouts_shouldNotKnockoutHealthyPokemon() {
//        PokemonInPlay active = new PokemonInPlay(UUID.randomUUID(), 60, false, "Squirtle", "Water");
//        player1.setActivePokemon(active);
//
//        knockoutService.checkAndProcessKnockouts(gameState);
//
//        assertNotNull(player1.getActivePokemon());
//        assertEquals(6, player2.getPrizeCards()); // Opponent keeps 6 prizes
//    }
//
//    @Test
//    void checkAndProcessKnockouts_shouldKnockoutAndAwardOnePrizeForNormalPokemon() {
//        PokemonInPlay active = new PokemonInPlay(UUID.randomUUID(), 60, false, "Squirtle", "Water");
//        active.takeDamage(6); // 60 damage -> KO
//        player1.setActivePokemon(active);
//
//        knockoutService.checkAndProcessKnockouts(gameState);
//
//        assertNull(player1.getActivePokemon());
//        assertEquals(5, player2.getPrizeCards()); // Opponent took 1 prize
//    }
//
//    @Test
//    void checkAndProcessKnockouts_shouldKnockoutAndAwardTwoPrizesForExPokemon() {
//        PokemonInPlay active = new PokemonInPlay(UUID.randomUUID(), 180, true, "Mewtwo-EX", "Psychic");
//        active.takeDamage(18); // 180 damage -> KO
//        player1.setActivePokemon(active);
//
//        knockoutService.checkAndProcessKnockouts(gameState);
//
//        assertNull(player1.getActivePokemon());
//        assertEquals(4, player2.getPrizeCards()); // Opponent took 2 prizes
//    }
//
//    @Test
//    void checkAndProcessKnockouts_shouldKnockoutBenchedPokemonAndAwardPrize() {
//        PokemonInPlay benched = new PokemonInPlay(UUID.randomUUID(), 50, false, "Weedle", "Water");
//        benched.takeDamage(5); // 50 damage -> KO
//        player1.getBench().add(benched);
//
//        knockoutService.checkAndProcessKnockouts(gameState);
//
//        assertTrue(player1.getBench().isEmpty());
//        assertEquals(5, player2.getPrizeCards()); // Opponent took 1 prize
//    }
//}
//
