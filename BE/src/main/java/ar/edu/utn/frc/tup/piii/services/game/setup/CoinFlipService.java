package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.enums.CoinFlipResult;
import org.springframework.stereotype.Service;

import java.util.Random;

/**
 * Service responsible for simulating a coin flip.
 * Used during game setup to determine the starting player and for various card effects.
 */
//TODO : COIN FLIP DUPLICADO APLICADO PARA FIX TEMPORAL PARA COMPILACION
@Service("setupCoinFlipService")
public class CoinFlipService {

    private final Random random;

    public CoinFlipService() {
        this.random = new Random();
    }

    /**
     * Flips a coin and returns the result.
     * @return HEADS or TAILS
     */
    public CoinFlipResult flip() {
        return random.nextBoolean() ? CoinFlipResult.HEADS : CoinFlipResult.TAILS;
    }
}
