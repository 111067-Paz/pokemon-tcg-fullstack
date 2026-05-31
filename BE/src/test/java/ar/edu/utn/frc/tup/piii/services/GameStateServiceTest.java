package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.game.GameStateDTO;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.setup.CardDummyFactory;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameStateServiceTest {

    private final GameStateService gameStateService = new GameStateService();

    @Test
    void testMapToDTOForPlayer1() {
        // Setup GameState
        GameState state = new GameState();
        state.setMatchId(100L);
        state.setStatus(GameStatus.SETUP);
        state.setTurnNumber(1);
        state.setActivePlayerId(10L);
        state.setTurnPhase(TurnPhase.DRAW);
        state.setFirstTurnOfGame(true);

        // Setup Player 1
        PlayerState p1 = new PlayerState();
        p1.setUserId(10L);
        CardDTO card1 = CardDummyFactory.createBasicPokemon("Pikachu");
        CardInstance ci1 = new CardInstance(UUID.randomUUID(), card1);
        p1.getHand().add(ci1);
        
        CardDTO energy = CardDummyFactory.createEnergyCard("Lightning");
        CardInstance ciEnergy = new CardInstance(UUID.randomUUID(), energy);
        p1.getDiscardPile().add(ciEnergy);

        // Setup Active Pokemon for P1
        PokemonInPlay activeP1 = new PokemonInPlay();
        activeP1.setInPlayId(UUID.randomUUID());
        activeP1.setBaseCard(ci1);
        activeP1.setCurrentHp(60);
        activeP1.setDamageCounters(0);
        activeP1.getAttachedEnergies().add(ciEnergy);
        activeP1.setConditions(Set.of(SpecialCondition.POISONED));
        p1.setActivePokemon(activeP1);

        // Setup Player 2
        PlayerState p2 = new PlayerState();
        p2.setUserId(20L);
        CardDTO card2 = CardDummyFactory.createBasicPokemon("Charmander");
        CardInstance ci2 = new CardInstance(UUID.randomUUID(), card2);
        p2.getHand().add(ci2); // Player 2 has 1 card in hand

        state.setPlayer1State(p1);
        state.setPlayer2State(p2);

        // Map DTO from Player 1's perspective
        GameStateDTO dto = gameStateService.mapToDTO(state, 10L);

        // Verifications
        assertNotNull(dto);
        assertEquals(100L, dto.matchId());
        assertEquals(GameStatus.SETUP, dto.status());
        assertEquals(1, dto.turnNumber());
        assertEquals(10L, dto.activePlayerId());
        assertEquals(TurnPhase.DRAW, dto.turnPhase());
        assertTrue(dto.isFirstTurnOfGame());

        // Player 1 View verification (myView)
        assertNotNull(dto.myView());
        assertEquals(10L, dto.myView().userId());
        assertEquals(1, dto.myView().hand().size());
        assertEquals(ci1.getInstanceId(), dto.myView().hand().get(0).getId()); // Flyweight identity check!
        assertEquals("Pikachu", dto.myView().hand().get(0).getName());
        assertEquals(1, dto.myView().discardPile().size());
        assertEquals(ciEnergy.getInstanceId(), dto.myView().discardPile().get(0).getId());

        // Active Pokemon verification
        assertNotNull(dto.myView().activePokemon());
        assertEquals(activeP1.getInPlayId(), dto.myView().activePokemon().inPlayId());
        assertEquals("Pikachu", dto.myView().activePokemon().baseCard().getName());
        assertEquals(ci1.getInstanceId(), dto.myView().activePokemon().baseCard().getId());
        assertEquals(60, dto.myView().activePokemon().currentHp());
        assertEquals(0, dto.myView().activePokemon().damageCounters());
        assertEquals(1, dto.myView().activePokemon().attachedEnergies().size());
        assertEquals(ciEnergy.getInstanceId(), dto.myView().activePokemon().attachedEnergies().get(0).getId());
        assertTrue(dto.myView().activePokemon().conditions().contains("POISONED"));

        // Player 2 View verification (opponentView)
        assertNotNull(dto.opponentView());
        assertEquals(20L, dto.opponentView().userId());
        assertEquals(1, dto.opponentView().handSize()); // Hand is hidden, size exposed!
    }

    @Test
    void testMapToDTOForPlayer2() {
        // Setup GameState
        GameState state = new GameState();
        state.setMatchId(100L);
        state.setStatus(GameStatus.SETUP);
        state.setTurnNumber(1);
        state.setActivePlayerId(10L);
        state.setTurnPhase(TurnPhase.DRAW);
        state.setFirstTurnOfGame(true);

        // Setup Player 1
        PlayerState p1 = new PlayerState();
        p1.setUserId(10L);
        CardDTO card1 = CardDummyFactory.createBasicPokemon("Pikachu");
        CardInstance ci1 = new CardInstance(UUID.randomUUID(), card1);
        p1.getHand().add(ci1); // Player 1 has 1 card in hand

        // Setup Player 2
        PlayerState p2 = new PlayerState();
        p2.setUserId(20L);
        CardDTO card2 = CardDummyFactory.createBasicPokemon("Charmander");
        CardInstance ci2 = new CardInstance(UUID.randomUUID(), card2);
        p2.getHand().add(ci2);

        state.setPlayer1State(p1);
        state.setPlayer2State(p2);

        // Map DTO from Player 2's perspective
        GameStateDTO dto = gameStateService.mapToDTO(state, 20L);

        // Verifications
        assertNotNull(dto);
        assertEquals(20L, dto.myView().userId());
        assertEquals(1, dto.myView().hand().size());
        assertEquals(ci2.getInstanceId(), dto.myView().hand().get(0).getId());
        assertEquals("Charmander", dto.myView().hand().get(0).getName());

        // Opponent View verification (Player 1)
        assertEquals(10L, dto.opponentView().userId());
        assertEquals(1, dto.opponentView().handSize()); // Secret hand!
    }
}
