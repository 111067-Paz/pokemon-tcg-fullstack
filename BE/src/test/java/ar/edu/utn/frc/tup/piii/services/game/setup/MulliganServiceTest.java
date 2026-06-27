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

        // Opponent has a Basic Pokemon (satisfied, does not need mulligan)
        CardDTO pikachu = CardDummyFactory.createBasicPokemon("Pikachu");
        opponent.getHand().add(new CardInstance(UUID.randomUUID(), pikachu));

        for (int i = 0; i < 10; i++) {
            player.getDeck().addLast(new CardInstance(UUID.randomUUID(), pikachu));
        }

        CardDTO drawCard = CardDummyFactory.createTrainerCard("Draw Card");
        opponent.getDeck().addLast(new CardInstance(UUID.randomUUID(), drawCard));

        mulliganService.applyMulligan(player, opponent);

        assertEquals(1, player.getMulliganCount());
        assertEquals(7, player.getHand().size());
        assertEquals(1, opponent.getHand().size());
        assertEquals(1, opponent.getPendingMulliganBonusDraws());
    }

    @Test
    void testApplyMulligan_accumulatesBonusDrawsAcrossMultipleMulligans() {
        // Opponent has a Basic Pokemon
        CardDTO pikachu = CardDummyFactory.createBasicPokemon("Pikachu");
        opponent.getHand().add(new CardInstance(UUID.randomUUID(), pikachu));

        for (int i = 0; i < 10; i++) {
            player.getDeck().addLast(new CardInstance(UUID.randomUUID(), pikachu));
        }

        mulliganService.applyMulligan(player, opponent);
        mulliganService.applyMulligan(player, opponent);

        assertEquals(2, player.getMulliganCount());
        assertEquals(2, opponent.getPendingMulliganBonusDraws());
    }

    @Test
    void testApplyMulligan_simultaneousMulliganDoesNotGrantBonus() {
        CardDTO energyCard = CardDummyFactory.createEnergyCard("Fire Energy");
        // Both players need a mulligan initially
        player.getHand().add(new CardInstance(UUID.randomUUID(), energyCard));
        opponent.getHand().add(new CardInstance(UUID.randomUUID(), energyCard));

        CardDTO pikachu = CardDummyFactory.createBasicPokemon("Pikachu");
        for (int i = 0; i < 10; i++) {
            player.getDeck().addLast(new CardInstance(UUID.randomUUID(), pikachu));
            opponent.getDeck().addLast(new CardInstance(UUID.randomUUID(), pikachu));
        }

        // P1 shuffles first (0 -> 1)
        mulliganService.applyMulligan(player, opponent);
        // Opponent (P2) still needs a mulligan, so P2 should not get a bonus
        assertEquals(0, opponent.getPendingMulliganBonusDraws());

        // P2 shuffles second (0 -> 1)
        mulliganService.applyMulligan(opponent, player);
        // Player (P1) is now satisfied (drew Pikachu), but since they did a mulligan in this same round (mulliganCount=1 > playerMulliganCountBefore=0), P1 should not get a bonus
        assertEquals(0, player.getPendingMulliganBonusDraws());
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
