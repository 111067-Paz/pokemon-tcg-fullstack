package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CoinFlipResult;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GameSetupServiceTest {

    @Mock
    private CoinFlipService coinFlipService;

    @Mock
    private MulliganService mulliganService;

    @InjectMocks
    private GameSetupService gameSetupService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testSetupGameFlow() {
        Long matchId = 1L;
        Long p1Id = 10L;
        Long p2Id = 20L;
        List<CardDTO> deck = createMockDeck();

        when(coinFlipService.flip()).thenReturn(CoinFlipResult.HEADS);
        when(mulliganService.needsMulligan(any())).thenReturn(false);

        GameState result = gameSetupService.setupGame(matchId, p1Id, new ArrayList<>(deck), p2Id, new ArrayList<>(deck));

        assertNotNull(result);
        assertEquals(matchId, result.getMatchId());
        assertEquals(GameStatus.ACTIVE, result.getStatus());
        assertEquals(p1Id, result.getActivePlayerId()); // Heads means p1 starts
        
        // Check Player 1
        assertEquals(p1Id, result.getPlayer1State().getUserId());
        assertNotNull(result.getPlayer1State().getActivePokemon());
        assertEquals(6, result.getPlayer1State().getHand().size());
        assertEquals(6, result.getPlayer1State().getPrizeCards().size());
        assertEquals(47, result.getPlayer1State().getDeck().size()); // 60 - 7 - 6 = 47

        // Check Player 2
        assertEquals(p2Id, result.getPlayer2State().getUserId());
        assertNotNull(result.getPlayer2State().getActivePokemon());
        assertEquals(6, result.getPlayer2State().getHand().size());
        assertEquals(6, result.getPlayer2State().getPrizeCards().size());
        assertEquals(47, result.getPlayer2State().getDeck().size());

        // Verify interactions
        verify(mulliganService, times(2)).needsMulligan(any());
        verify(mulliganService, never()).applyMulligan(any(), any());
        verify(coinFlipService, times(1)).flip();
    }

    @Test
    void testInitializeDecksAndDraw_NoMulligan() {
        Long matchId = 1L;
        Long p1Id = 10L;
        Long p2Id = 20L;
        List<CardDTO> deck = createMockDeck();

        when(coinFlipService.flip()).thenReturn(CoinFlipResult.HEADS);
        when(mulliganService.needsMulligan(any())).thenReturn(false);

        GameState result = gameSetupService.initializeDecksAndDraw(matchId, p1Id, new ArrayList<>(deck), p2Id, new ArrayList<>(deck));

        assertNotNull(result);
        assertEquals(GameStatus.ACTIVE, result.getStatus()); // No mulligan needed -> ACTIVE
        verify(mulliganService, times(2)).needsMulligan(any());
    }

    @Test
    void testInitializeDecksAndDraw_MulliganPending() {
        Long matchId = 1L;
        Long p1Id = 10L;
        Long p2Id = 20L;
        List<CardDTO> deck = createMockDeck();

        when(coinFlipService.flip()).thenReturn(CoinFlipResult.HEADS);
        when(mulliganService.needsMulligan(any())).thenReturn(true); // Mulligan needed!

        GameState result = gameSetupService.initializeDecksAndDraw(matchId, p1Id, new ArrayList<>(deck), p2Id, new ArrayList<>(deck));

        assertNotNull(result);
        assertEquals(GameStatus.MULLIGAN_PENDING, result.getStatus()); // Mulligan pending
        verify(mulliganService, times(1)).needsMulligan(any());
    }

    private List<CardDTO> createMockDeck() {
        List<CardDTO> deck = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            deck.add(CardDummyFactory.createBasicPokemon("Card " + i));
        }
        return deck;
    }
}
