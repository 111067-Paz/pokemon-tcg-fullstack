package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.game.action.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exceptions.CardNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.ConcurrentActionException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckAccessDeniedException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckValidationException;
import ar.edu.utn.frc.tup.piii.exceptions.ExternalServiceException;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidCredentialsException;
import ar.edu.utn.frc.tup.piii.exceptions.MatchAlreadyFullException;
import ar.edu.utn.frc.tup.piii.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.MatchNotJoinableException;
import ar.edu.utn.frc.tup.piii.exceptions.PlayerAlreadyInMatchException;
import ar.edu.utn.frc.tup.piii.exceptions.UserNotFoundException;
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

    private static final String GENERIC_ERROR_MESSAGE = "Internal server error. Please try again later.";

    private final MatchPlayService matchPlayService;
    private final UserService userService;

    public GameWebSocketController(MatchPlayService matchPlayService, UserService userService) {
        this.matchPlayService = matchPlayService;
        this.userService = userService;
    }

    @MessageMapping("/matches/{matchId}/actions")
    public void handleGameAction(
            @DestinationVariable Long matchId,
            @Payload GameActionRequest request,
            Principal principal) {

        Long playerId = extractPlayerId(principal);
        matchPlayService.executePlayerAction(matchId, playerId, request);
    }

    @MessageMapping("/matches/{matchId}/reconnect")
    public void handleReconnect(
            @DestinationVariable Long matchId,
            Principal principal) {

        Long playerId = extractPlayerId(principal);
        matchPlayService.reconnectPlayer(matchId, playerId);
    }

    /**
     * Maps known domain exceptions to controlled client messages and hides
     * internal exception details behind a generic 500 error for unexpected failures.
     */
    @MessageExceptionHandler(Exception.class)
    @SendToUser("/queue/errors")
    public ErrorApi handleWebSocketException(Exception ex) {
        HttpStatus status;
        String clientMessage;

        if (ex instanceof GameNotFoundException
                || ex instanceof MatchNotFoundException
                || ex instanceof CardNotFoundException
                || ex instanceof DeckNotFoundException
                || ex instanceof UserNotFoundException) {
            status = HttpStatus.NOT_FOUND;
            clientMessage = ex.getMessage();
            log.warn("WebSocket resource not found: {}", ex.getMessage());
        } else if (ex instanceof MatchNotJoinableException
                || ex instanceof MatchAlreadyFullException
                || ex instanceof PlayerAlreadyInMatchException
                || ex instanceof ConcurrentActionException
                || ex instanceof IllegalStateException) {
            status = HttpStatus.CONFLICT;
            clientMessage = ex.getMessage();
            log.warn("WebSocket conflict: {}", ex.getMessage());
        } else if (ex instanceof OptimisticLockException
                || ex instanceof ObjectOptimisticLockingFailureException) {
            status = HttpStatus.CONFLICT;
            clientMessage = "Concurrent action detected. Please retry.";
            log.warn("WebSocket optimistic lock failure: {}", ex.getMessage());
        } else if (ex instanceof DeckAccessDeniedException) {
            status = HttpStatus.FORBIDDEN;
            clientMessage = ex.getMessage();
            log.warn("WebSocket access denied: {}", ex.getMessage());
        } else if (ex instanceof InvalidCredentialsException) {
            status = HttpStatus.UNAUTHORIZED;
            clientMessage = ex.getMessage();
            log.warn("WebSocket unauthorized: {}", ex.getMessage());
        } else if (ex instanceof DeckValidationException
                || ex instanceof IllegalArgumentException) {
            status = HttpStatus.BAD_REQUEST;
            clientMessage = ex.getMessage();
            log.warn("WebSocket invalid request: {}", ex.getMessage());
        } else if (ex instanceof ExternalServiceException) {
            status = HttpStatus.BAD_GATEWAY;
            clientMessage = ex.getMessage();
            log.error("WebSocket external service failure", ex);
        } else {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            clientMessage = GENERIC_ERROR_MESSAGE;
            log.error("Unexpected WebSocket action failure", ex);
        }

        return ErrorApi.builder()
                .timestamp(LocalDateTime.now().toString())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(clientMessage)
                .build();
    }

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
