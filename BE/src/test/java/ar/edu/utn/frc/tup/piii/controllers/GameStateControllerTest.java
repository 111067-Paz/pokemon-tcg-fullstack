package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchSetupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameStateControllerTest {

    @Mock
    private MatchSetupService matchSetupService;

    @Mock
    private UserService userService;

    @InjectMocks
    private GameStateController gameStateController;

    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        userDetails = mock(UserDetails.class);
    }

    @Test
    void setReady_shouldCallServiceAndReturnNoContent() {
        Long matchId = 1L;
        String email = "test@test.com";
        UserDTO userDTO = new UserDTO(10L, "test", email, true, LocalDateTime.now());

        when(userDetails.getUsername()).thenReturn(email);
        when(userService.findByEmail(email)).thenReturn(userDTO);
        doNothing().when(matchSetupService).setPlayerReady(matchId, 10L);

        ResponseEntity<Void> response = gameStateController.setReady(matchId, userDetails);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(userService).findByEmail(email);
        verify(matchSetupService).setPlayerReady(matchId, 10L);
    }

    @Test
    void setReady_shouldThrowExceptionWhenUserDetailsIsNull() {
        Long matchId = 1L;

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            gameStateController.setReady(matchId, null);
        });

        assertEquals("Authenticated user is required.", exception.getMessage());
        verifyNoInteractions(userService);
        verifyNoInteractions(matchSetupService);
    }
}
