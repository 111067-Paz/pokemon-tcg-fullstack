package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.game.action.DrawCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.game.action.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exceptions.DeckAccessDeniedException;
import ar.edu.utn.frc.tup.piii.exceptions.ExternalServiceException;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidCredentialsException;
import ar.edu.utn.frc.tup.piii.exceptions.MatchNotJoinableException;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchPlayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.core.Authentication;

import java.security.Principal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class GameWebSocketControllerTest {

    @InjectMocks
    private GameWebSocketController gameWebSocketController;

    @Mock
    private MatchPlayService matchPlayService;

    @Mock
    private UserService userService;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testHandleGameActionSuccess() {
        Long matchId = 1L;
        Long playerId = 5L;
        String email = "test@example.com";

        GameActionRequest request = mock(DrawCardRequest.class);
        Authentication principal = mock(Authentication.class);
        when(principal.getName()).thenReturn(email);

        User user = new User("testuser", email, "passwordHash");
        user.setId(playerId);

        when(userService.getEntityByEmail(email)).thenReturn(user);

        gameWebSocketController.handleGameAction(matchId, request, principal);

        verify(userService).getEntityByEmail(email);
        verify(matchPlayService).executePlayerAction(matchId, playerId, request);
    }

    @Test
    public void testHandleReconnectSuccess() {
        Long matchId = 1L;
        Long playerId = 5L;
        String email = "test@example.com";

        Authentication principal = mock(Authentication.class);
        when(principal.getName()).thenReturn(email);

        User user = new User("testuser", email, "passwordHash");
        user.setId(playerId);

        when(userService.getEntityByEmail(email)).thenReturn(user);

        gameWebSocketController.handleReconnect(matchId, principal);

        verify(userService).getEntityByEmail(email);
        verify(matchPlayService).reconnectPlayer(matchId, playerId);
    }

    @Test
    public void testHandleGameActionUnauthenticated() {
        Long matchId = 1L;
        GameActionRequest request = mock(DrawCardRequest.class);
        Principal principal = mock(Principal.class);

        assertThrows(IllegalStateException.class, () ->
                gameWebSocketController.handleGameAction(matchId, request, principal)
        );

        verify(matchPlayService, never()).executePlayerAction(any(), any(), any());
    }

    @Test
    public void testHandleWebSocketException_GameNotFound() {
        Exception ex = new GameNotFoundException("Game not found");
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(404, response.getStatus());
        assertEquals("Not Found", response.getError());
        assertEquals("Game not found", response.getMessage());
    }

    @Test
    public void testHandleWebSocketException_MatchNotJoinable() {
        Exception ex = new MatchNotJoinableException(1L);
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(409, response.getStatus());
        assertEquals("Conflict", response.getError());
    }

    @Test
    public void testHandleWebSocketException_DeckAccessDenied() {
        Exception ex = new DeckAccessDeniedException(10L);
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(403, response.getStatus());
        assertEquals("Forbidden", response.getError());
    }

    @Test
    public void testHandleWebSocketException_InvalidCredentials() {
        Exception ex = new InvalidCredentialsException();
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(401, response.getStatus());
        assertEquals("Unauthorized", response.getError());
    }

    @Test
    public void testHandleWebSocketException_ExternalServiceException() {
        Exception ex = new ExternalServiceException("Service failed");
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(502, response.getStatus());
        assertEquals("Bad Gateway", response.getError());
    }

    @Test
    public void testHandleWebSocketException_IllegalArgument() {
        Exception ex = new IllegalArgumentException("Invalid target");
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(400, response.getStatus());
        assertEquals("Bad Request", response.getError());
        assertEquals("Invalid target", response.getMessage());
    }

    @Test
    public void testHandleWebSocketException_IllegalState() {
        Exception ex = new IllegalStateException("Match already started");
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(409, response.getStatus());
        assertEquals("Conflict", response.getError());
        assertEquals("Match already started", response.getMessage());
    }

    @Test
    public void testHandleWebSocketException_GenericExceptionHidesInternalDetails() {
        Exception ex = new RuntimeException("Sensitive SQL exception detail");
        ErrorApi response = gameWebSocketController.handleWebSocketException(ex);

        assertEquals(500, response.getStatus());
        assertEquals("Internal Server Error", response.getError());
        assertEquals("Internal server error. Please try again later.", response.getMessage());
    }
}
