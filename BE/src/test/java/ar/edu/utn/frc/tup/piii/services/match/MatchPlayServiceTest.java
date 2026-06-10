package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.game.action.DrawCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.game.action.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import ar.edu.utn.frc.tup.piii.services.game.action.DrawCard;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameResult;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
    private MatchRepository matchRepository;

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
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);

        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        GameAction mockAction = mock(DrawCard.class);
        when(mockRequest.toAction()).thenReturn(mockAction);

        GameState mockState = new GameState();
        mockState.setMatchId(matchId);
        mockState.setTurnNumber(1);

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(matchRepository.saveAndFlush(matchEntity)).thenReturn(matchEntity);
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{\"actionType\":\"DRAW_CARD\"}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        GameEvent mockEvent = new GameEvent("DRAW_CARD", "Test Message", playerId);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of(mockEvent));

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        assertNotNull(matchEntity.getUpdatedAt());
        verify(matchRepository).findById(matchId);
        verify(matchRepository).saveAndFlush(matchEntity);
        verify(gamePersistenceService).getLatestSnapshot(matchId);
        verify(objectMapper).readValue(mockJson, GameState.class);
        verify(gameEngine).processAction(mockState, playerId, mockAction);
        verify(gamePersistenceService).saveSnapshot(matchId, mockJson);
        verify(gameLogService).logAction(eq(matchId), eq(1), eq(GameActionType.DRAW_CARD), eq(10L), eq("{\"actionType\":\"DRAW_CARD\"}"), eq("Test Message"));
        verify(webSocketEventPublisher).publishGameResult(eq(matchId), eq(mockUpdatedState), any());
    }

    @Test
    public void testExecutePlayerActionSnapshotNotFound() {
        Long matchId = 1L;
        Long playerId = 10L;
        GameActionRequest mockRequest = mock(DrawCardRequest.class);

        when(matchRepository.findById(matchId)).thenReturn(Optional.empty());

        assertThrows(GameNotFoundException.class, () -> {
            matchPlayService.executePlayerAction(matchId, playerId, mockRequest);
        });

        verify(matchRepository).findById(matchId);
        verify(matchRepository, never()).saveAndFlush(any());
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

    @Test
    public void testExecutePlayerAction_InvalidGameActionTypeSkipsLogging() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);

        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        GameAction mockAction = mock(DrawCard.class);
        when(mockRequest.toAction()).thenReturn(mockAction);

        GameState mockState = new GameState();
        mockState.setMatchId(matchId);
        mockState.setTurnNumber(1);

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(matchRepository.saveAndFlush(matchEntity)).thenReturn(matchEntity);
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{\"actionType\":\"INVALID\"}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        GameEvent mockEvent = new GameEvent("INVALID_TYPE", "Invalid event", playerId);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of(mockEvent));

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        // Verify that gameLogService is NOT called for invalid action type
        verify(gameLogService, never()).logAction(any(), any(), any(), any(), any(), any());
        verify(webSocketEventPublisher).publishGameResult(eq(matchId), eq(mockUpdatedState), any());
    }

    @Test
    public void testExecutePlayerAction_NullPlayerIdSkipsLogging() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);

        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        GameAction mockAction = mock(DrawCard.class);
        when(mockRequest.toAction()).thenReturn(mockAction);

        GameState mockState = new GameState();
        mockState.setMatchId(matchId);
        mockState.setTurnNumber(1);

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(matchRepository.saveAndFlush(matchEntity)).thenReturn(matchEntity);
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{\"actionType\":\"DRAW_CARD\"}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        GameEvent mockEvent = new GameEvent("DRAW_CARD", "Test Message", null); // null playerId
        GameResult mockResult = new GameResult(mockUpdatedState, List.of(mockEvent));

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        // Verify that gameLogService is NOT called for null playerId
        verify(gameLogService, never()).logAction(any(), any(), any(), any(), any(), any());
        verify(webSocketEventPublisher).publishGameResult(eq(matchId), eq(mockUpdatedState), any());
    }
}