package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.dtos.game.action.request.GameActionRequest;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameResult;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Imperative orchestrator shell to coordinate state persistence, 
 * the pure functional rules GameEngine call, immutable audit logging
 * and the publication of secure views via WebSocket.
 */
@Service
public class MatchPlayService {

    private final GamePersistenceService gamePersistenceService;
    private final GameEngine gameEngine;
    private final GameLogService gameLogService;
    private final WebSocketEventPublisher webSocketEventPublisher;
    private final ObjectMapper objectMapper;

    public MatchPlayService(GamePersistenceService gamePersistenceService,
                            GameEngine gameEngine,
                            GameLogService gameLogService,
                            WebSocketEventPublisher webSocketEventPublisher,
                            ObjectMapper objectMapper) {
        this.gamePersistenceService = gamePersistenceService;
        this.gameEngine = gameEngine;
        this.gameLogService = gameLogService;
        this.webSocketEventPublisher = webSocketEventPublisher;
        this.objectMapper = objectMapper;
    }

    /**
     * Loads the game state from the latest JSON snapshot, delegates the action to the pure rules engine,
     * persists the new snapshot (under JPA optimistic locking), registers audit logs
     * and notifies clients with custom and secure views.
     *
     * @param matchId the match ID
     * @param playerId the player ID executing the action
     * @param request the polymorphic DTO describing the action
     */
    @Transactional
    public void executePlayerAction(Long matchId, Long playerId, GameActionRequest request) {
        // a. Load game state from the latest snapshot
        String snapshotJson = gamePersistenceService.getLatestSnapshot(matchId);
        if (snapshotJson == null) {
            throw new GameNotFoundException("No game snapshot found for match: " + matchId);
        }

        GameState currentState;
        try {
            currentState = objectMapper.readValue(snapshotJson, GameState.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize game state snapshot", e);
        }

        // Convert the polymorphic request to domain GameAction
        GameAction action = request.toAction();

        // b. Process in the pure functional core
        GameResult result = gameEngine.processAction(currentState, playerId, action);

        // c. Persist the updated snapshot
        String updatedSnapshotJson;
        try {
            updatedSnapshotJson = objectMapper.writeValueAsString(result.getUpdatedState());
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize updated game state snapshot", e);
        }
        gamePersistenceService.saveSnapshot(matchId, updatedSnapshotJson);

        // Register the events in the audit log
        if (result.getEvents() != null) {
            for (GameEvent event : result.getEvents()) {
                gameLogService.logAction(
                    matchId,
                    event.getType(),
                    event.getPlayerId() != null ? event.getPlayerId().toString() : null,
                    event.getMessage()
                );
            }
        }

        // d. Publish secure views and independent events via WebSocket
        webSocketEventPublisher.publishGameResult(matchId, result.getUpdatedState(), result.getEvents());
    }

    /**
     * Allows the reconnection of a player by sending their updated secure view.
     *
     * @param matchId the match ID
     * @param playerId the ID of the reconnecting player
     */
    public void reconnectPlayer(Long matchId, Long playerId) {
        String snapshotJson = gamePersistenceService.getLatestSnapshot(matchId);
        if (snapshotJson == null) {
            throw new GameNotFoundException("No game snapshot found for match: " + matchId);
        }

        GameState currentState;
        try {
            currentState = objectMapper.readValue(snapshotJson, GameState.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize game state snapshot for reconnection", e);
        }

        // Sends the current state (re-publishes the private views)
        webSocketEventPublisher.publishGameResult(matchId, currentState, null);
    }
}
