package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.game.GameStateDTO;
import ar.edu.utn.frc.tup.piii.services.GameStateService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.websocket.event.GameEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Publicador de eventos en tiempo real que se encarga de enviar notificaciones públicas
 * y vistas privadas seguras a los jugadores suscritos a un match.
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
     * Publica los eventos ocurridos y actualiza las vistas privadas de cada jugador.
     *
     * @param matchId el ID de la partida
     * @param state el estado actual del juego
     * @param events la lista de eventos ocurridos en el turno/acción
     */
    public void publishGameResult(Long matchId, GameState state, List<GameEvent> events) {
        // 1. Publicar eventos en el topic público de la partida
        if (events != null) {
            for (GameEvent event : events) {
                messagingTemplate.convertAndSend("/topic/matches/" + matchId, event);
            }
        }

        // 2. Enviar vista segura al jugador 1
        if (state.getPlayer1State() != null && state.getPlayer1State().getUserId() != null) {
            Long p1Id = state.getPlayer1State().getUserId();
            GameStateDTO p1View = gameStateService.mapToDTO(state, p1Id);
            messagingTemplate.convertAndSend("/queue/matches/" + matchId + "/players/" + p1Id, p1View);
        }

        // 3. Enviar vista segura al jugador 2
        if (state.getPlayer2State() != null && state.getPlayer2State().getUserId() != null) {
            Long p2Id = state.getPlayer2State().getUserId();
            GameStateDTO p2View = gameStateService.mapToDTO(state, p2Id);
            messagingTemplate.convertAndSend("/queue/matches/" + matchId + "/players/" + p2Id, p2View);
        }
    }
}
