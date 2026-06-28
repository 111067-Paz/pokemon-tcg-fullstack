package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.game.GameStateDTO;
import ar.edu.utn.frc.tup.piii.services.GameStateService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.concurrent.ScheduledExecutorService;

import static org.mockito.Mockito.*;

public class WebSocketEventPublisherTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private GameStateService gameStateService;

    @InjectMocks
    private WebSocketEventPublisher webSocketEventPublisher;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testPublishGameResult_WithEventsAndBothPlayers() {
        // Arrange
        Long matchId = 100L;
        Long player1Id = 1L;
        Long player2Id = 2L;

        GameState state = new GameState();
        PlayerState p1State = new PlayerState();
        p1State.setUserId(player1Id);
        PlayerState p2State = new PlayerState();
        p2State.setUserId(player2Id);
        state.setPlayer1State(p1State);
        state.setPlayer2State(p2State);

        GameEvent event1 = new GameEvent("DRAW", "Player 1 drew a card", player1Id);
        List<GameEvent> events = List.of(event1);

        GameStateDTO p1View = mock(GameStateDTO.class);
        GameStateDTO p2View = mock(GameStateDTO.class);

        when(gameStateService.mapToDTO(state, player1Id)).thenReturn(p1View);
        when(gameStateService.mapToDTO(state, player2Id)).thenReturn(p2View);

        // Act
        webSocketEventPublisher.publishGameResult(matchId, state, events);

        // Assert
        // Verified events published to a topic
        verify(messagingTemplate).convertAndSend("/topic/matches/" + matchId, event1);

        // Verified views published to respective queues
        verify(gameStateService).mapToDTO(state, player1Id);
        verify(messagingTemplate).convertAndSend("/queue/matches/" + matchId + "/players/" + player1Id, p1View);

        verify(gameStateService).mapToDTO(state, player2Id);
        verify(messagingTemplate).convertAndSend("/queue/matches/" + matchId + "/players/" + player2Id, p2View);
    }

    @Test
    public void testPublishGameResult_NoEventsAndOnlyOnePlayer() {
        // Arrange
        Long matchId = 100L;
        Long player1Id = 1L;

        GameState state = new GameState();
        PlayerState p1State = new PlayerState();
        p1State.setUserId(player1Id);
        state.setPlayer1State(p1State);
        // p2 is null

        GameStateDTO p1View = mock(GameStateDTO.class);
        when(gameStateService.mapToDTO(state, player1Id)).thenReturn(p1View);

        // Act
        webSocketEventPublisher.publishGameResult(matchId, state, null);

        // Assert
        verify(messagingTemplate, never()).convertAndSend(eq("/topic/matches/" + matchId), any(GameEvent.class));
        
        verify(messagingTemplate).convertAndSend("/queue/matches/" + matchId + "/players/" + player1Id, p1View);
        verify(messagingTemplate, never()).convertAndSend(contains("/players/null"), any(Object.class));
    }

    @Test
    public void testPublishGameResult_WithCoinFlipEvent_DelaysOthers() {
        // Arrange
        Long matchId = 100L;
        Long player1Id = 1L;

        GameState state = new GameState();
        PlayerState p1State = new PlayerState();
        p1State.setUserId(player1Id);
        state.setPlayer1State(p1State);

        GameEvent coinFlipEvent = new GameEvent("COIN_FLIP", "Flipped coin: HEADS", player1Id);
        GameEvent damageEvent = new GameEvent("DAMAGE_APPLIED", "20 damage", player1Id);
        List<GameEvent> events = List.of(coinFlipEvent, damageEvent);

        GameStateDTO p1View = mock(GameStateDTO.class);
        when(gameStateService.mapToDTO(state, player1Id)).thenReturn(p1View);

        ScheduledExecutorService mockScheduler = mock(ScheduledExecutorService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(webSocketEventPublisher, "scheduler", mockScheduler);

        // Act
        webSocketEventPublisher.publishGameResult(matchId, state, events);

        // Assert
        // Verify COIN_FLIP is sent immediately
        verify(messagingTemplate).convertAndSend("/topic/matches/" + matchId, coinFlipEvent);
        // Verify damage event is NOT sent immediately
        verify(messagingTemplate, never()).convertAndSend("/topic/matches/" + matchId, damageEvent);
        // Verify secure views are NOT sent immediately
        verify(messagingTemplate, never()).convertAndSend(eq("/queue/matches/" + matchId + "/players/" + player1Id), any(Object.class));

        // Verify scheduler is invoked to run after 3000 milliseconds and capture runnable
        org.mockito.ArgumentCaptor<Runnable> runnableCaptor = org.mockito.ArgumentCaptor.forClass(Runnable.class);
        verify(mockScheduler).schedule(runnableCaptor.capture(), eq(3000L), eq(java.util.concurrent.TimeUnit.MILLISECONDS));

        // Act - Run the scheduled task
        Runnable capturedRunnable = runnableCaptor.getValue();
        capturedRunnable.run();

        // Assert - verify delayed messages are sent
        verify(messagingTemplate).convertAndSend("/topic/matches/" + matchId, damageEvent);
        verify(messagingTemplate).convertAndSend("/queue/matches/" + matchId + "/players/" + player1Id, p1View);
    }

    @Test
    public void testPublishGameResult_DelayedRunnableThrowsException() {
        Long matchId = 100L;
        Long player1Id = 1L;

        GameState state = new GameState();
        PlayerState p1State = new PlayerState();
        p1State.setUserId(player1Id);
        state.setPlayer1State(p1State);

        GameEvent coinFlipEvent = new GameEvent("COIN_FLIP", "Flipped coin: HEADS", player1Id);
        List<GameEvent> events = List.of(coinFlipEvent);

        ScheduledExecutorService mockScheduler = mock(ScheduledExecutorService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(webSocketEventPublisher, "scheduler", mockScheduler);

        webSocketEventPublisher.publishGameResult(matchId, state, events);

        org.mockito.ArgumentCaptor<Runnable> runnableCaptor = org.mockito.ArgumentCaptor.forClass(Runnable.class);
        verify(mockScheduler).schedule(runnableCaptor.capture(), eq(3000L), eq(java.util.concurrent.TimeUnit.MILLISECONDS));

        // Force exception when sending secure views
        when(gameStateService.mapToDTO(any(), anyLong())).thenThrow(new RuntimeException("Map failed"));

        // Running it should not throw and crash the thread, it logs and returns
        runnableCaptor.getValue().run();
    }

    @Test
    public void testShutdown() throws Exception {
        ScheduledExecutorService mockScheduler = mock(ScheduledExecutorService.class);
        when(mockScheduler.awaitTermination(anyLong(), any())).thenReturn(true);
        org.springframework.test.util.ReflectionTestUtils.setField(webSocketEventPublisher, "scheduler", mockScheduler);

        webSocketEventPublisher.shutdown();

        verify(mockScheduler).shutdown();
    }

    @Test
    public void testShutdown_AwaitTerminationReturnsFalse() throws Exception {
        ScheduledExecutorService mockScheduler = mock(ScheduledExecutorService.class);
        when(mockScheduler.awaitTermination(anyLong(), any())).thenReturn(false);
        org.springframework.test.util.ReflectionTestUtils.setField(webSocketEventPublisher, "scheduler", mockScheduler);

        webSocketEventPublisher.shutdown();

        verify(mockScheduler).shutdown();
        verify(mockScheduler).shutdownNow();
    }

    @Test
    public void testShutdown_AwaitTerminationInterrupted() throws Exception {
        ScheduledExecutorService mockScheduler = mock(ScheduledExecutorService.class);
        when(mockScheduler.awaitTermination(anyLong(), any())).thenThrow(new InterruptedException("Interrupted"));
        org.springframework.test.util.ReflectionTestUtils.setField(webSocketEventPublisher, "scheduler", mockScheduler);

        webSocketEventPublisher.shutdown();

        verify(mockScheduler).shutdown();
        verify(mockScheduler).shutdownNow();
    }
}
