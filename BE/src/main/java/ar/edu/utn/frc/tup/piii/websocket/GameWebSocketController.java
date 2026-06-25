package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.game.action.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exceptions.*;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchPlayService;
import jakarta.persistence.OptimisticLockException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.LocalDateTime;

/**
 * WebSocket controller in charge of receiving game actions and 
 * reconnection requests from clients in real time via the STOMP protocol.
 */
@Controller
@Slf4j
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
     * Handles exceptions thrown during WebSocket actions processing.
     * Maps them to correct HttpStatus and reports back to user via private errors queue.
     */
    @MessageExceptionHandler(Exception.class)
    @SendToUser("/queue/errors")
    public ErrorApi handleWebSocketException(Exception ex) {
        log.warn("WebSocket action execution failed: {}", ex.getMessage(), ex);

        HttpStatus status = HttpStatus.BAD_REQUEST;
        String errorName = HttpStatus.BAD_REQUEST.getReasonPhrase();

        if (ex instanceof GameNotFoundException ||
            ex instanceof MatchNotFoundException ||
            ex instanceof CardNotFoundException ||
            ex instanceof DeckNotFoundException ||
            ex instanceof UserNotFoundException) {
            status = HttpStatus.NOT_FOUND;
            errorName = HttpStatus.NOT_FOUND.getReasonPhrase();
        } else if (ex instanceof MatchNotJoinableException ||
                   ex instanceof MatchAlreadyFullException ||
                   ex instanceof PlayerAlreadyInMatchException ||
                   ex instanceof ConcurrentActionException ||
                   ex instanceof OptimisticLockException ||
                   ex instanceof ObjectOptimisticLockingFailureException) {
            status = HttpStatus.CONFLICT;
            errorName = HttpStatus.CONFLICT.getReasonPhrase();
        } else if (ex instanceof DeckAccessDeniedException) {
            status = HttpStatus.FORBIDDEN;
            errorName = HttpStatus.FORBIDDEN.getReasonPhrase();
        } else if (ex instanceof InvalidCredentialsException) {
            status = HttpStatus.UNAUTHORIZED;
            errorName = HttpStatus.UNAUTHORIZED.getReasonPhrase();
        } else if (ex instanceof ExternalServiceException) {
            status = HttpStatus.BAD_GATEWAY;
            errorName = HttpStatus.BAD_GATEWAY.getReasonPhrase();
        }

        return ErrorApi.builder()
                .timestamp(LocalDateTime.now().toString())
                .status(status.value())
                .error(errorName)
                .message(ex.getMessage())
                .build();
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
