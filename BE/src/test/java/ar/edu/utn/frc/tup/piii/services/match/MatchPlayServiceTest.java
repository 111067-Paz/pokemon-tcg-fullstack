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
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@Tag("unit")
@DisplayName("MatchPlayService")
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
    @DisplayName("executePlayerAction: si la publicacion WebSocket falla, el snapshot y el log ya persistidos NO se revierten")
    public void executePlayerAction_whenWebSocketPublishFails_doesNotPropagateAndKeepsPersistedState() throws Exception {
        // GIVEN: el pipeline completo (snapshot + log) se ejecuta normalmente, pero la
        // publicacion WS lanza una excepcion (ej. broker caido / fallo de transporte transitorio).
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

        doThrow(new org.springframework.messaging.MessagingException("Broker unreachable"))
                .when(webSocketEventPublisher).publishGameResult(eq(matchId), eq(mockUpdatedState), any());

        // WHEN: no debe propagar la excepcion (si lo hiciera, @Transactional revertiria
        // el snapshot y el log ya escritos por una falla de transporte no relacionada con los datos)
        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        // THEN: el snapshot y el log de auditoria ya se efectivizaron antes del intento de publicacion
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

    // --- MatchEntity.status sync (GameStatus -> MatchStatus), lines 101-113 of MatchPlayService ---
    // Gap previo: ningun test fijaba GameState.status en el estado actualizado, por lo que el
    // bloque entero de sincronizacion quedaba sin ejecutar (status siempre null -> guard en false).

    @ParameterizedTest(name = "GameStatus.{0} -> MatchStatus.{1}")
    @DisplayName("executePlayerAction: sincroniza MatchEntity.status segun el GameStatus del snapshot actualizado")
    @CsvSource({
            "WAITING, WAITING",
            "SETUP, SETUP",
            "COIN_FLIP_PENDING, SETUP",
            "MULLIGAN_PENDING, SETUP",
            "SETUP_PLACEMENT, SETUP",
            "ACTIVE, ACTIVE",
            "FINISHED, FINISHED"
    })
    public void executePlayerAction_whenUpdatedStatusChanges_syncsMatchEntityStatusAndPersists(
            GameStatus updatedGameStatus, MatchStatus expectedMatchStatus) throws Exception {
        // GIVEN: el match en BD arranca en un status que nunca coincide con el esperado,
        // para forzar que la rama "match.getStatus() != newMatchStatus" sea verdadera.
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        matchEntity.setStatus(null);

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
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        mockUpdatedState.setStatus(updatedGameStatus);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of());

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        // WHEN
        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        // THEN: el MatchEntity persistido refleja el nuevo status y se guarda explicitamente
        assertEquals(expectedMatchStatus, matchEntity.getStatus());
        verify(matchRepository).save(matchEntity);
    }

    @Test
    @DisplayName("executePlayerAction: cuando MatchEntity.status ya coincide con el GameStatus mapeado, no vuelve a persistir")
    public void executePlayerAction_whenMatchStatusAlreadyMatchesMappedStatus_doesNotPersistAgain() throws Exception {
        // GIVEN: el match en BD ya esta FINISHED y el snapshot actualizado tambien reporta FINISHED
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        matchEntity.setStatus(MatchStatus.FINISHED);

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
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        mockUpdatedState.setStatus(GameStatus.FINISHED);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of());

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        // WHEN
        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        // THEN: status sigue FINISHED y NO se llama a save() para el sync (la guarda de igualdad bloquea la escritura redundante)
        assertEquals(MatchStatus.FINISHED, matchEntity.getStatus());
        verify(matchRepository, never()).save(any());
    }

    @Test
    @DisplayName("executePlayerAction: cuando el GameStatus actualizado es null, no toca MatchEntity.status")
    public void executePlayerAction_whenUpdatedStatusIsNull_doesNotSyncMatchStatus() throws Exception {
        // GIVEN: el snapshot actualizado no trae status (camino null del guard externo)
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        matchEntity.setStatus(MatchStatus.ACTIVE);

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
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        mockUpdatedState.setStatus(null);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of());

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        // WHEN
        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        // THEN: el status original se preserva intacto y no se dispara ningun save de sincronizacion
        assertEquals(MatchStatus.ACTIVE, matchEntity.getStatus());
        verify(matchRepository, never()).save(any());
    }

    @Test
    public void testExecutePlayerAction_GameEndLogsSuccessfully() throws Exception {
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
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{\"actionType\":\"SURRENDER\"}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        GameEvent mockEvent = new GameEvent("GAME_END", "Game ended. Winner ID: 10 via SURRENDER", playerId);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of(mockEvent));

        when(gameEngine.processAction(eq(mockState), eq(playerId), eq(mockAction))).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        verify(gameLogService).logAction(
            eq(matchId),
            eq(1),
            eq(GameActionType.GAME_END),
            eq(playerId),
            eq("{\"actionType\":\"SURRENDER\"}"),
            eq("Game ended. Winner ID: 10 via SURRENDER")
        );
        verify(webSocketEventPublisher).publishGameResult(eq(matchId), eq(mockUpdatedState), any());
    }

    @Test
    public void executePlayerAction_DeserializationFails_ThrowsRuntimeException() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        
        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenThrow(new RuntimeException("JSON error"));
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> 
            matchPlayService.executePlayerAction(matchId, playerId, mock(DrawCardRequest.class)));
        assertEquals("Failed to deserialize game state snapshot", exception.getMessage());
    }

    @Test
    public void executePlayerAction_UpdatedSerializationFails_ThrowsRuntimeException() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        
        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(new GameState());
        
        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        when(mockRequest.toAction()).thenReturn(mock(DrawCard.class));
        when(gameEngine.processAction(any(), any(), any())).thenReturn(new GameResult(new GameState(), List.of()));
        
        when(objectMapper.writeValueAsString(any(GameState.class))).thenThrow(new RuntimeException("JSON error"));
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> 
            matchPlayService.executePlayerAction(matchId, playerId, mockRequest));
        assertEquals("Failed to serialize updated game state snapshot", exception.getMessage());
    }

    @Test
    public void executePlayerAction_PayloadSerializationFails_UsesEmptyJson() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        
        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(new GameState());
        
        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        when(mockRequest.toAction()).thenReturn(mock(DrawCard.class));
        
        GameEvent mockEvent = new GameEvent("DRAW_CARD", "Test", playerId);
        when(gameEngine.processAction(any(), any(), any())).thenReturn(new GameResult(new GameState(), List.of(mockEvent)));
        when(objectMapper.writeValueAsString(any(GameState.class))).thenReturn(mockJson);
        
        when(objectMapper.writeValueAsString(mockRequest)).thenThrow(new RuntimeException("Serialization failed"));
        
        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);
        
        verify(gameLogService).logAction(eq(matchId), eq(0), eq(GameActionType.DRAW_CARD), eq(playerId), eq("{}"), eq("Test"));
    }

    @Test
    public void executePlayerAction_LogActionFails_ContinuesWithoutBreaking() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        
        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(new GameState());
        
        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        when(mockRequest.toAction()).thenReturn(mock(DrawCard.class));
        
        GameEvent mockEvent = new GameEvent("DRAW_CARD", "Test", playerId);
        when(gameEngine.processAction(any(), any(), any())).thenReturn(new GameResult(new GameState(), List.of(mockEvent)));
        when(objectMapper.writeValueAsString(any(GameState.class))).thenReturn(mockJson);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");
        
        doThrow(new RuntimeException("DB Error")).when(gameLogService).logAction(any(), anyInt(), any(), any(), any(), any());
        
        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);
        
        verify(webSocketEventPublisher).publishGameResult(any(), any(), any());
    }

    @Test
    public void reconnectPlayer_DeserializationFails_ThrowsRuntimeException() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn("{}");
        when(objectMapper.readValue("{}", GameState.class)).thenThrow(new RuntimeException("Deserialization failed"));
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> 
            matchPlayService.reconnectPlayer(matchId, playerId));
        assertEquals("Failed to deserialize game state snapshot for reconnection", exception.getMessage());
    }

    @Test
    public void testExecutePlayerAction_SurrenderRequestNoSnapshotP1() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        ar.edu.utn.frc.tup.piii.entities.User player1 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player1.getId()).thenReturn(10L);
        ar.edu.utn.frc.tup.piii.entities.User player2 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player2.getId()).thenReturn(20L);
        matchEntity.setPlayer1(player1);
        matchEntity.setPlayer2(player2);

        ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest request = new ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest();

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(null);

        matchPlayService.executePlayerAction(matchId, playerId, request);

        assertEquals(MatchStatus.FINISHED, matchEntity.getStatus());
        assertEquals(player2, matchEntity.getWinner());
        verify(matchRepository).save(matchEntity);
        verify(webSocketEventPublisher).publishGameResult(eq(matchId), eq(null), any());
    }

    @Test
    public void testExecutePlayerAction_SurrenderRequestNoSnapshotP2() throws Exception {
        Long matchId = 1L;
        Long playerId = 20L;
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        ar.edu.utn.frc.tup.piii.entities.User player1 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player1.getId()).thenReturn(10L);
        ar.edu.utn.frc.tup.piii.entities.User player2 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player2.getId()).thenReturn(20L);
        matchEntity.setPlayer1(player1);
        matchEntity.setPlayer2(player2);

        ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest request = new ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest();

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(null);

        matchPlayService.executePlayerAction(matchId, playerId, request);

        assertEquals(MatchStatus.FINISHED, matchEntity.getStatus());
        assertEquals(player1, matchEntity.getWinner());
        verify(matchRepository).save(matchEntity);
    }

    @Test
    public void testExecutePlayerAction_SurrenderRequestNoSnapshotWebSocketFails() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        ar.edu.utn.frc.tup.piii.entities.User player1 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player1.getId()).thenReturn(10L);
        matchEntity.setPlayer1(player1);

        ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest request = new ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest();

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(null);
        doThrow(new RuntimeException("WS Error")).when(webSocketEventPublisher).publishGameResult(any(), any(), any());

        // Should not throw, transaction should commit
        matchPlayService.executePlayerAction(matchId, playerId, request);
        assertEquals(MatchStatus.FINISHED, matchEntity.getStatus());
    }

    @Test
    public void testExecutePlayerAction_GameFinishedWinnerP1() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        ar.edu.utn.frc.tup.piii.entities.User player1 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player1.getId()).thenReturn(10L);
        ar.edu.utn.frc.tup.piii.entities.User player2 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player2.getId()).thenReturn(20L);
        matchEntity.setPlayer1(player1);
        matchEntity.setPlayer2(player2);
        matchEntity.setStatus(MatchStatus.ACTIVE);

        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        GameAction mockAction = mock(DrawCard.class);
        when(mockRequest.toAction()).thenReturn(mockAction);

        GameState mockState = new GameState();
        mockState.setMatchId(matchId);

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        mockUpdatedState.setStatus(GameStatus.FINISHED);
        mockUpdatedState.setWinnerId(10L);
        mockUpdatedState.setVictoryType(ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of());

        when(gameEngine.processAction(any(), any(), any())).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        assertEquals(MatchStatus.FINISHED, matchEntity.getStatus());
        assertEquals(player1, matchEntity.getWinner());
        assertEquals(ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES, matchEntity.getVictoryType());
        verify(matchRepository).save(matchEntity);
    }

    @Test
    public void testExecutePlayerAction_GameFinishedWinnerP2() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        ar.edu.utn.frc.tup.piii.entities.User player1 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player1.getId()).thenReturn(10L);
        ar.edu.utn.frc.tup.piii.entities.User player2 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player2.getId()).thenReturn(20L);
        matchEntity.setPlayer1(player1);
        matchEntity.setPlayer2(player2);
        matchEntity.setStatus(MatchStatus.ACTIVE);

        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        GameAction mockAction = mock(DrawCard.class);
        when(mockRequest.toAction()).thenReturn(mockAction);

        GameState mockState = new GameState();
        mockState.setMatchId(matchId);

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        mockUpdatedState.setStatus(GameStatus.FINISHED);
        mockUpdatedState.setWinnerId(20L);
        mockUpdatedState.setVictoryType(ar.edu.utn.frc.tup.piii.enums.VictoryType.DECK_OUT);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of());

        when(gameEngine.processAction(any(), any(), any())).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        assertEquals(MatchStatus.FINISHED, matchEntity.getStatus());
        assertEquals(player2, matchEntity.getWinner());
        assertEquals(ar.edu.utn.frc.tup.piii.enums.VictoryType.DECK_OUT, matchEntity.getVictoryType());
        verify(matchRepository).save(matchEntity);
    }

    @Test
    public void testExecutePlayerAction_GameFinishedWinnerNull() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        ar.edu.utn.frc.tup.piii.entities.User player1 = mock(ar.edu.utn.frc.tup.piii.entities.User.class);
        when(player1.getId()).thenReturn(10L);
        matchEntity.setPlayer1(player1);
        matchEntity.setStatus(MatchStatus.ACTIVE);

        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        GameAction mockAction = mock(DrawCard.class);
        when(mockRequest.toAction()).thenReturn(mockAction);

        GameState mockState = new GameState();
        mockState.setMatchId(matchId);

        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(mockState);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");

        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        mockUpdatedState.setStatus(GameStatus.FINISHED);
        mockUpdatedState.setWinnerId(null);
        GameResult mockResult = new GameResult(mockUpdatedState, List.of());

        when(gameEngine.processAction(any(), any(), any())).thenReturn(mockResult);
        when(objectMapper.writeValueAsString(mockUpdatedState)).thenReturn(mockJson);

        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);

        assertEquals(MatchStatus.FINISHED, matchEntity.getStatus());
        verify(matchRepository).save(matchEntity);
    }

    @Test
    public void testExecutePlayerAction_InvalidPlayerIdLteZero() throws Exception {
        Long matchId = 1L;
        Long playerId = 10L;
        String mockJson = "{\"matchId\":1}";
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setId(matchId);
        
        when(matchRepository.findById(matchId)).thenReturn(Optional.of(matchEntity));
        when(gamePersistenceService.getLatestSnapshot(matchId)).thenReturn(mockJson);
        when(objectMapper.readValue(mockJson, GameState.class)).thenReturn(new GameState());
        
        GameActionRequest mockRequest = mock(DrawCardRequest.class);
        when(mockRequest.toAction()).thenReturn(mock(DrawCard.class));
        
        GameEvent mockEvent = new GameEvent("DRAW_CARD", "Test", 0L); 
        when(gameEngine.processAction(any(), any(), any())).thenReturn(new GameResult(new GameState(), List.of(mockEvent)));
        when(objectMapper.writeValueAsString(any(GameState.class))).thenReturn(mockJson);
        when(objectMapper.writeValueAsString(mockRequest)).thenReturn("{}");
        
        matchPlayService.executePlayerAction(matchId, playerId, mockRequest);
        
        verify(gameLogService, never()).logAction(any(), anyInt(), any(), any(), any(), any());
    }
}