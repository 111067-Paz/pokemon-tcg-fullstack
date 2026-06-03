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
}
