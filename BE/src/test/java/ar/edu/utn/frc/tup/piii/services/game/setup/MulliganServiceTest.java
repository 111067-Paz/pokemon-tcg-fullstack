package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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
        CardDTO basicPokemon = createCard("Pikachu", "Pokemon", "Basic");
        player.getHand().add(basicPokemon);

        mulliganService.processMulligan(player, opponent);

        assertEquals(0, player.getMulliganCount());
        assertEquals(1, player.getHand().size());
        assertEquals("Pikachu", player.getHand().get(0).name());
    }

    @Test
    void testMulliganTriggersWhenNoBasicPokemon() {
        // Hand with only energy
        player.getHand().add(createCard("Fire Energy", "Energy", "Basic"));
        
        // Deck has a basic pokemon to eventually break the loop
        CardDTO pikachu = createCard("Pikachu", "Pokemon", "Basic");
        for (int i = 0; i < 59; i++) {
            player.getDeck().addLast(pikachu);
        }
        
        // Opponent deck
        opponent.getDeck().addLast(createCard("Draw Card", "Trainer", "Item"));

        mulliganService.processMulligan(player, opponent);

        assertTrue(player.getMulliganCount() > 0);
        assertEquals(7, player.getHand().size());
        assertTrue(player.getHand().stream().anyMatch(c -> "Pikachu".equals(c.name())));
        assertEquals(1, opponent.getHand().size()); // Opponent drew 1 for the mulligan
    }

    private CardDTO createCard(String name, String supertype, String... subtypes) {
        return new CardDTO(
            UUID.randomUUID(),
            "xy1-1",
            name,
            supertype,
            Arrays.asList(subtypes),
            "url", "url", "xy1", "XY"
        );
    }
}
