package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.game.action.request.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.game.MatchPlayService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * Controlador de WebSockets encargado de recibir las acciones de juego y 
 * solicitudes de reconexión de los clientes en tiempo real a través del protocolo STOMP.
 */
@Controller
public class GameWebSocketController {

    private final MatchPlayService matchPlayService;
    private final UserService userService;

    public GameWebSocketController(MatchPlayService matchPlayService, UserService userService) {
        this.matchPlayService = matchPlayService;
        this.userService = userService;
    }

    /**
     * Recibe acciones de juego enviadas por el cliente a /app/matches/{matchId}/actions.
     * La identidad del jugador se extrae de forma segura a través del principal de Spring Security.
     *
     * @param matchId el ID de la partida
     * @param request la petición de acción de juego polimórfica deserializada
     * @param principal el usuario autenticado en la conexión websocket
     */
    @MessageMapping("/matches/{matchId}/actions")
    public void handleGameAction(
            @DestinationVariable Long matchId,
            @Payload GameActionRequest request,
            Principal principal) {
        
        Long playerId = extractPlayerId(principal);
        matchPlayService.executePlayerAction(matchId, playerId, request);
    }

    /**
     * Recibe peticiones de reconexión de juego de un cliente en /app/matches/{matchId}/reconnect.
     * Re-envía el estado actual con la vista segura que le corresponde a dicho jugador.
     *
     * @param matchId el ID de la partida
     * @param principal el usuario autenticado
     */
    @MessageMapping("/matches/{matchId}/reconnect")
    public void handleReconnect(
            @DestinationVariable Long matchId,
            Principal principal) {
        
        Long playerId = extractPlayerId(principal);
        matchPlayService.reconnectPlayer(matchId, playerId);
    }

    /**
     * Extrae el ID del usuario/jugador a partir del Principal autenticado.
     */
    private Long extractPlayerId(Principal principal) {
        if (principal instanceof Authentication) {
            String email = principal.getName();
            if (email != null) {
                User user = userService.getEntityByEmail(email);
                if (user != null) {
                    return user.getId();
                }
            }
        }
        throw new IllegalStateException("User not authenticated or not found in session");
    }
}
