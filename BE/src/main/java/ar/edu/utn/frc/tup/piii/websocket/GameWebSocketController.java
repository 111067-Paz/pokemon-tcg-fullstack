package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.game.action.request.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchPlayService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * WebSocket controller in charge of receiving game actions and 
 * reconnection requests from clients in real time via the STOMP protocol.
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
     * Receives game actions sent by the client to /app/matches/{matchId}/actions.
     * The player's identity is extracted securely via the Spring Security principal.
     *
     * @param matchId the match ID
     * @param request the deserialized polymorphic game action request
     * @param principal the authenticated user in the websocket connection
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
     * Receives game reconnection requests from a client on /app/matches/{matchId}/reconnect.
     * Re-sends the current state with the secure view corresponding to that player.
     *
     * @param matchId the match ID
     * @param principal the authenticated user
     */
    @MessageMapping("/matches/{matchId}/reconnect")
    public void handleReconnect(
            @DestinationVariable Long matchId,
            Principal principal) {
        
        Long playerId = extractPlayerId(principal);
        matchPlayService.reconnectPlayer(matchId, playerId);
    }

    /**
     * Extracts the user/player ID from the authenticated Principal.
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
