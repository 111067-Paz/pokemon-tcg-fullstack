package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MulliganServiceTest {

    private MulliganService mulliganService;
    private PlayerState player;
    private PlayerState opponent;

    @BeforeEach
    void setUp() {
        mulliganService = new MulliganService();
        player = new PlayerState();
        opponent = new PlayerState();
    }

    @Test
    void testNoMulliganWhenBasicPokemonPresent() {
        CardDTO basicPokemon = CardDummyFactory.createBasicPokemon("Pikachu");
        player.getHand().add(new CardInstance(UUID.randomUUID(), basicPokemon));

        assertFalse(mulliganService.needsMulligan(player));
    }

    @Test
    void testNeedsMulliganWhenNoBasicPokemon() {
        CardDTO energyCard = CardDummyFactory.createEnergyCard("Fire Energy");
        player.getHand().add(new CardInstance(UUID.randomUUID(), energyCard));

        assertTrue(mulliganService.needsMulligan(player));
    }

    @Test
    void testApplyMulligan() {
        CardDTO energyCard = CardDummyFactory.createEnergyCard("Fire Energy");
        player.getHand().add(new CardInstance(UUID.randomUUID(), energyCard));

        CardDTO pikachu = CardDummyFactory.createBasicPokemon("Pikachu");
        for (int i = 0; i < 10; i++) {
            player.getDeck().addLast(new CardInstance(UUID.randomUUID(), pikachu));
        }

        CardDTO drawCard = CardDummyFactory.createTrainerCard("Draw Card");
        opponent.getDeck().addLast(new CardInstance(UUID.randomUUID(), drawCard));

        mulliganService.applyMulligan(player, opponent);

        assertEquals(1, player.getMulliganCount());
        assertEquals(7, player.getHand().size());
        assertEquals(0, opponent.getHand().size());
        assertEquals(1, opponent.getPendingMulliganBonusDraws());
    }

    @Test
    void testApplyMulligan_accumulatesBonusDrawsAcrossMultipleMulligans() {
        CardDTO pikachu = CardDummyFactory.createBasicPokemon("Pikachu");
        for (int i = 0; i < 10; i++) {
            player.getDeck().addLast(new CardInstance(UUID.randomUUID(), pikachu));
        }

        mulliganService.applyMulligan(player, opponent);
        mulliganService.applyMulligan(player, opponent);

        assertEquals(2, player.getMulliganCount());
        assertEquals(0, opponent.getHand().size());
        assertEquals(2, opponent.getPendingMulliganBonusDraws());
    }

    @Test
    void testGrantPendingBonusDraws_drawsAccruedCardsAndResetsCounter() {
        CardDTO drawCard = CardDummyFactory.createTrainerCard("Draw Card");
        opponent.getDeck().addLast(new CardInstance(UUID.randomUUID(), drawCard));
        opponent.getDeck().addLast(new CardInstance(UUID.randomUUID(), drawCard));
        opponent.setPendingMulliganBonusDraws(2);

        mulliganService.grantPendingBonusDraws(opponent);

        assertEquals(2, opponent.getHand().size());
        assertEquals(0, opponent.getPendingMulliganBonusDraws());
    }

    @Test
    void testGrantPendingBonusDraws_doesNothingWhenNoneAccrued() {
        CardDTO drawCard = CardDummyFactory.createTrainerCard("Draw Card");
        opponent.getDeck().addLast(new CardInstance(UUID.randomUUID(), drawCard));

        mulliganService.grantPendingBonusDraws(opponent);

        assertEquals(0, opponent.getHand().size());
        assertEquals(1, opponent.getDeck().size());
    }
}
