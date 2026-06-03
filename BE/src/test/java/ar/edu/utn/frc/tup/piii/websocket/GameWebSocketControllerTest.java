package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.dtos.game.action.request.GameActionRequest;
import ar.edu.utn.frc.tup.piii.dtos.game.action.request.DrawCardRequest;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchPlayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.core.Authentication;

import java.security.Principal;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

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
        Principal principal = mock(Principal.class); // Not an instance of Authentication

        assertThrows(IllegalStateException.class, () -> {
            gameWebSocketController.handleGameAction(matchId, request, principal);
        });

        verify(matchPlayService, never()).executePlayerAction(any(), any(), any());
    }
}
