package ar.edu.utn.frc.tup.piii.services.game.engine.util;

import org.springframework.stereotype.Component;

import java.util.Random;
@Component("engineCoinFlipService")
public class CoinFlipService implements CoinFlipper {
    private final Random random = new Random();

    @Override
    public boolean flipCoin() {
        return random.nextBoolean();
    }
}
