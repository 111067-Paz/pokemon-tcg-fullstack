package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.dtos.game.action.request.GameActionRequest;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameResult;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import ar.edu.utn.frc.tup.piii.websocket.event.GameEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shell orquestador imperativo para coordinar la persistencia del estado, 
 * la llamada al GameEngine funcional puro de reglas, el registro de auditoría inmutable
 * y la publicación de vistas seguras vía WebSocket.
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
     * Carga el estado de juego desde el último snapshot JSON, delega la acción al motor de reglas puro,
     * persiste el nuevo snapshot (bajo bloqueo optimista de JPA), registra logs de auditoría
     * y notifica a los clientes con vistas personalizadas y seguras.
     *
     * @param matchId el ID de la partida
     * @param playerId el ID del jugador que ejecuta la acción
     * @param request el DTO polimórfico que describe la acción
     */
    @Transactional
    public void executePlayerAction(Long matchId, Long playerId, GameActionRequest request) {
        // a. Cargar estado de juego desde el último snapshot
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

        // Convertir el request polimórfico a GameAction de dominio
        GameAction action = request.toAction();

        // b. Procesar en el núcleo funcional puro
        GameResult result = gameEngine.processAction(currentState, playerId, action);

        // c. Persistir el snapshot actualizado
        String updatedSnapshotJson;
        try {
            updatedSnapshotJson = objectMapper.writeValueAsString(result.getUpdatedState());
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize updated game state snapshot", e);
        }
        gamePersistenceService.saveSnapshot(matchId, updatedSnapshotJson);

        // Registrar los eventos en el log de auditoría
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

        // d. Publicar vistas seguras y eventos independientes por WebSocket
        webSocketEventPublisher.publishGameResult(matchId, result.getUpdatedState(), result.getEvents());
    }

    /**
     * Permite la reconexión de un jugador enviándole su vista segura actualizada.
     *
     * @param matchId el ID de la partida
     * @param playerId el ID del jugador que se reconecta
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

        // Envía el estado actual (re-publica las vistas privadas)
        webSocketEventPublisher.publishGameResult(matchId, currentState, null);
    }
}
