package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.game.GameStateDTO;
import ar.edu.utn.frc.tup.piii.services.GameStateService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Real-time event publisher in charge of sending public notifications
 * and secure private views to players subscribed to a match.
 */
@Component
public class WebSocketEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;
    private final GameStateService gameStateService;

    public WebSocketEventPublisher(SimpMessagingTemplate messagingTemplate, GameStateService gameStateService) {
        this.messagingTemplate = messagingTemplate;
        this.gameStateService = gameStateService;
    }

    /**
     * Publishes occurred events and updates the private views of each player.
     *
     * @param matchId the match ID
     * @param state the current game state
     * @param events the list of events occurred in the turn/action
     */
    public void publishGameResult(Long matchId, GameState state, List<GameEvent> events) {
        // 1. Publish events to the public match topic
        if (events != null) {
            for (GameEvent event : events) {
                messagingTemplate.convertAndSend("/topic/matches/" + matchId, event);
            }
        }

        // 2. Send secure view to player 1
        if (state.getPlayer1State() != null && state.getPlayer1State().getUserId() != null) {
            Long p1Id = state.getPlayer1State().getUserId();
            GameStateDTO p1View = gameStateService.mapToDTO(state, p1Id);
            messagingTemplate.convertAndSend("/queue/matches/" + matchId + "/players/" + p1Id, p1View);
        }

        // 3. Send secure view to player 2
        if (state.getPlayer2State() != null && state.getPlayer2State().getUserId() != null) {
            Long p2Id = state.getPlayer2State().getUserId();
            GameStateDTO p2View = gameStateService.mapToDTO(state, p2Id);
            messagingTemplate.convertAndSend("/queue/matches/" + matchId + "/players/" + p2Id, p2View);
        }
    }
}
