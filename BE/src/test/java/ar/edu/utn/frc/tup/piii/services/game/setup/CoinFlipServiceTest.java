package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.enums.CoinFlipResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoinFlipServiceTest {

    private MatchCoinFlipService coinFlipService;

    @BeforeEach
    void setUp() {
        coinFlipService = new MatchCoinFlipService();
    }

    @Test
    void testFlipReturnsValidResult() {
        CoinFlipResult result = coinFlipService.flip();
        assertNotNull(result);
        assertTrue(result == CoinFlipResult.HEADS || result == CoinFlipResult.TAILS);
    }

    @Test
    void testFlipDistribution() {
        // Run many flips to ensure both results are possible
        int heads = 0;
        int tails = 0;
        int iterations = 1000;

        for (int i = 0; i < iterations; i++) {
            if (coinFlipService.flip() == CoinFlipResult.HEADS) {
                heads++;
            } else {
                tails++;
            }
        }

        assertTrue(heads > 0, "Should have at least some HEADS");
        assertTrue(tails > 0, "Should have at least some TAILS");
    }
}
