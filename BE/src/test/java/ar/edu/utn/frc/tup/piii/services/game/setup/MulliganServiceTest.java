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

        mulliganService.processMulligan(player, opponent);

        assertEquals(0, player.getMulliganCount());
        assertEquals(1, player.getHand().size());
        assertEquals("Pikachu", player.getHand().get(0).getCardDefinition().getName());
    }

    @Test
    void testMulliganTriggersWhenNoBasicPokemon() {
        // Hand with only energy
        CardDTO energyCard = CardDummyFactory.createEnergyCard("Fire Energy");
        player.getHand().add(new CardInstance(UUID.randomUUID(), energyCard));
        
        // Deck has a basic pokemon to eventually break the loop
        CardDTO pikachu = CardDummyFactory.createBasicPokemon("Pikachu");
        for (int i = 0; i < 59; i++) {
            player.getDeck().addLast(new CardInstance(UUID.randomUUID(), pikachu));
        }
        
        // Opponent deck
        CardDTO drawCard = CardDummyFactory.createTrainerCard("Draw Card");
        opponent.getDeck().addLast(new CardInstance(UUID.randomUUID(), drawCard));

        mulliganService.processMulligan(player, opponent);

        assertTrue(player.getMulliganCount() > 0);
        assertEquals(7, player.getHand().size());
        assertTrue(player.getHand().stream().anyMatch(c -> "Pikachu".equals(c.getCardDefinition().getName())));
        assertEquals(1, opponent.getHand().size()); // Opponent drew 1 for the mulligan
    }
}
