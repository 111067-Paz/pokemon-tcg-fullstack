package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.dtos.game.action.DrawCard;
import ar.edu.utn.frc.tup.piii.dtos.game.action.request.GameActionRequest;
import ar.edu.utn.frc.tup.piii.dtos.game.action.request.DrawCardRequest;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameResult;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class MatchPlayServiceTest {

    @InjectMocks
    private MatchPlayService matchPlayService;

    @Mock
    private GamePersistenceService gamePersistenceService;

    @Mock
    private GameEngine gameEngine;

    @Mock
    private GameLogService gameLogService;

    @Mock
    private WebSocketEventPublisher webSocketEventPublisher;

    @Mock
    private ObjectMapper objectMapper;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testExecutePlayerActionSuccess() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        
        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        GameAction mockAction = mock(DrawCard.class);
        when(mockRequest.toAction()).thenReturn(mockAction);

        GameState mockState = new GameState();
        mockState.setMatchId(matchId);

        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);
        
        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        GameEvent mockEvent = new GameEvent("TEST", "Test Message", playerId);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of(mockEvent));

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        verify(gamePersistenceService).getLatestSnapshot(matchId);
        verify(objectMapper).readValue(mockJson, GameState.class);
        verify(gameEngine).processAction(mockState, playerId, mockAction);
        verify(gamePersistenceService).saveSnapshot(matchId, mockJson);
        verify(gameLogService).logAction(eq(matchId), eq("TEST"), eq("10"), eq("Test Message"));
        verify(webSocketEventPublisher).publishGameResult(eq(matchId), eq(mockUpdatedState), any());
    }

    @Test
    public void testExecutePlayerActionSnapshotNotFound() {
        Long matchId = 1L;
        Long playerId = 10L;
        GameActionRequest mockRequest = mock(DrawCardRequest.class);

        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(null);

        assertThrows(GameNotFoundException.class, () -> {
            matchPlayService.executePlayerAction(matchId, playerId, mockRequest);
        });

        verify(gamePersistenceService, never()).saveSnapshot(any(), any());
    }

    @Test
    public void testReconnectPlayerSuccess() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        GameState mockState = new GameState();

        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);

        matchPlayService.reconnectPlayer(matchId, playerId);

        verify(webSocketEventPublisher).publishGameResult(eq(matchId), eq(mockState), eq(null));
    }
}
