package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.game.GameStateDTO;
import ar.edu.utn.frc.tup.piii.services.GameStateService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Real-time event publisher in charge of sending public notifications
 * and secure private views to players subscribed to a match.
 */
@Component
@Slf4j
public class WebSocketEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;
    private final GameStateService gameStateService;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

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
        boolean hasCoinFlip = false;
        List<GameEvent> coinFlipEvents = new ArrayList<>();
        List<GameEvent> otherEvents = new ArrayList<>();

        if (events != null) {
            for (GameEvent event : events) {
                if ("COIN_FLIP".equals(event.getType())) {
                    hasCoinFlip = true;
                    coinFlipEvents.add(event);
                } else {
                    otherEvents.add(event);
                }
            }
        }

        if (hasCoinFlip) {
            log.info("[WebSocketEventPublisher] COIN_FLIP event detected for match {}. Delaying other events and state updates.", matchId);
            
            // 1. Publish COIN_FLIP events immediately
            for (GameEvent event : coinFlipEvents) {
                messagingTemplate.convertAndSend("/topic/matches/" + matchId, event);
            }

            // 2. Schedule the rest of the events and the secure view updates after 3000ms
            scheduler.schedule(() -> {
                try {
                    for (GameEvent event : otherEvents) {
                        messagingTemplate.convertAndSend("/topic/matches/" + matchId, event);
                    }
                    sendSecureViews(matchId, state);
                    log.info("[WebSocketEventPublisher] Delayed events and state views published for match {}.", matchId);
                } catch (Exception e) {
                    log.error("Error publishing delayed game result for match {}", matchId, e);
                }
            }, 3000, TimeUnit.MILLISECONDS);
        } else {
            // Normal execution (no delay)
            if (events != null) {
                for (GameEvent event : events) {
                    messagingTemplate.convertAndSend("/topic/matches/" + matchId, event);
                }
            }
            sendSecureViews(matchId, state);
        }
    }

    private void sendSecureViews(Long matchId, GameState state) {
        // Send secure view to player 1
        if (state.getPlayer1State() != null && state.getPlayer1State().getUserId() != null) {
            Long p1Id = state.getPlayer1State().getUserId();
            GameStateDTO p1View = gameStateService.mapToDTO(state, p1Id);
            messagingTemplate.convertAndSend("/queue/matches/" + matchId + "/players/" + p1Id, p1View);
        }

        // Send secure view to player 2
        if (state.getPlayer2State() != null && state.getPlayer2State().getUserId() != null) {
            Long p2Id = state.getPlayer2State().getUserId();
            GameStateDTO p2View = gameStateService.mapToDTO(state, p2Id);
            messagingTemplate.convertAndSend("/queue/matches/" + matchId + "/players/" + p2Id, p2View);
        }
    }

    @PreDestroy
    public void shutdown() {
        log.info("[WebSocketEventPublisher] Shutting down ScheduledExecutorService...");
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(800, TimeUnit.MILLISECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
