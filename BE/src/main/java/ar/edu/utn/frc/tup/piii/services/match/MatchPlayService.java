package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.game.action.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameResult;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Imperative orchestrator shell to coordinate state persistence, 
 * the pure functional rules GameEngine call, immutable audit logging
 * and the publication of secure views via WebSocket.
 */
@Service
@Slf4j
public class MatchPlayService {

    private final GamePersistenceService gamePersistenceService;
    private final GameEngine gameEngine;
    private final GameLogService gameLogService;
    private final WebSocketEventPublisher webSocketEventPublisher;
    private final MatchRepository matchRepository;
    private final ObjectMapper objectMapper;

    public MatchPlayService(GamePersistenceService gamePersistenceService,
                            GameEngine gameEngine,
                            GameLogService gameLogService,
                            WebSocketEventPublisher webSocketEventPublisher,
                            MatchRepository matchRepository,
                            ObjectMapper objectMapper) {
        this.gamePersistenceService = gamePersistenceService;
        this.gameEngine = gameEngine;
        this.gameLogService = gameLogService;
        this.webSocketEventPublisher = webSocketEventPublisher;
        this.matchRepository = matchRepository;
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
        MatchEntity match = matchRepository.findById(matchId)
                .orElseThrow(() -> new GameNotFoundException("No match found for match: " + matchId));

        match.setUpdatedAt(LocalDateTime.now());
        matchRepository.saveAndFlush(match);

        // a. Load game state from the latest snapshot
        String snapshotJson = gamePersistenceService.getLatestSnapshot(matchId);
        if (snapshotJson == null) {
            if (request instanceof ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest) {
                match.setStatus(MatchStatus.FINISHED);
                if (match.getPlayer1().getId().equals(playerId)) {
                    match.setWinner(match.getPlayer2());
                } else if (match.getPlayer2() != null) {
                    match.setWinner(match.getPlayer1());
                }
                matchRepository.save(match);
                log.info("[MatchPlay] Surrendered match {} at DB level because no snapshot existed.", matchId);
                
                try {
                    webSocketEventPublisher.publishGameResult(matchId, null, java.util.List.of(
                        new GameEvent("GAME_END", "Player surrendered. Winner ID: " + (match.getWinner() != null ? match.getWinner().getId() : "none") + " via SURRENDER", match.getWinner() != null ? match.getWinner().getId() : null)
                    ));
                } catch (Exception e) {
                    log.error("Failed to publish WebSocket update for lobby surrender of match {}: {}", matchId, e.getMessage(), e);
                }
                return;
            }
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

        // Mirror the in-memory game state status onto the persisted Match entity so
        // the lobby/database matches the current game snapshot status (e.g. SETUP, ACTIVE, FINISHED).
        if (result.getUpdatedState().getStatus() != null) {
            MatchStatus newMatchStatus = switch (result.getUpdatedState().getStatus()) {
                case WAITING -> MatchStatus.WAITING;
                case SETUP, COIN_FLIP_PENDING, MULLIGAN_PENDING, SETUP_PLACEMENT -> MatchStatus.SETUP;
                case ACTIVE -> MatchStatus.ACTIVE;
                case FINISHED -> MatchStatus.FINISHED;
            };
            if (match.getStatus() != newMatchStatus) {
                match.setStatus(newMatchStatus);
                if (newMatchStatus == MatchStatus.FINISHED) {
                    Long winnerId = result.getUpdatedState().getWinnerId();
                    if (winnerId != null) {
                        if (winnerId.equals(match.getPlayer1().getId())) {
                            match.setWinner(match.getPlayer1());
                        } else if (match.getPlayer2() != null && winnerId.equals(match.getPlayer2().getId())) {
                            match.setWinner(match.getPlayer2());
                        }
                    }
                    match.setVictoryType(result.getUpdatedState().getVictoryType());
                }
                matchRepository.save(match);
                log.info("[MatchPlay] Syncing match {} status to {}", matchId, newMatchStatus);
            }
        }

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(request);
        } catch (Exception e) {
            payloadJson = "{}";
        }

        // Register the events in the audit log
        if (result.getEvents() != null) {
            for (GameEvent event : result.getEvents()) {
                try {
                    // Validate action type
                    ar.edu.utn.frc.tup.piii.enums.GameActionType actionType;
                    try {
                        actionType = ar.edu.utn.frc.tup.piii.enums.GameActionType.valueOf(event.getType().toUpperCase());
                    } catch (IllegalArgumentException e) {
                        log.warn("Invalid GameActionType in event: {} from event type: {}", event.getType(), e.getMessage());
                        continue;
                    }

                    // Validate player ID
                    Long eventPlayerId = event.getPlayerId();
                    if (eventPlayerId == null || eventPlayerId <= 0) {
                        log.warn("Invalid or null playerId in event: {}", eventPlayerId);
                        continue;
                    }

                    // Log the action with typed parameters
                    gameLogService.logAction(
                        matchId,
                        currentState.getTurnNumber(),
                        actionType,
                        eventPlayerId,
                        payloadJson,
                        event.getMessage()
                    );
                } catch (Exception e) {
                    log.error("Unexpected error while logging action for match {}: {}", matchId, e.getMessage(), e);
                    // Continue logging other events; do not break the transaction
                }
            }
        }

        // d. Publish secure views and independent events via WebSocket.
        // This is a best-effort side effect, not caught up in the @Transactional boundary:
        // the snapshot, status sync and audit log above are already valid and persisted.
        // A transient WS/broker failure here must NOT roll back that already-correct state
        // (the client can recover the latest state via reconnectPlayer/polling).
        try {
            webSocketEventPublisher.publishGameResult(matchId, result.getUpdatedState(), result.getEvents());
        } catch (Exception e) {
            log.error("Failed to publish WebSocket update for match {}: {}", matchId, e.getMessage(), e);
        }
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
