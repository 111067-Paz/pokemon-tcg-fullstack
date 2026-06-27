package ar.edu.utn.frc.tup.piii.services.game.engine.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CoinFlipServiceTest {

    @Test
    void testFlipCoin() {
        CoinFlipService coinFlipService = new CoinFlipService();
        
        boolean seenTrue = false;
        boolean seenFalse = false;
        
        // Loop a reasonable number of times to hit both true and false
        for (int i = 0; i < 100; i++) {
            boolean result = coinFlipService.flipCoin();
            if (result) {
                seenTrue = true;
            } else {
                seenFalse = true;
            }
            if (seenTrue && seenFalse) {
                break;
            }
        }
        
        assertTrue(seenTrue, "Should have flipped true (Heads) at least once");
        assertTrue(seenFalse, "Should have flipped false (Tails) at least once");
    }
}
