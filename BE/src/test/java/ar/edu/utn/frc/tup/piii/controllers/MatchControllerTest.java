package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.CreateMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.JoinMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchControllerTest {

    @Mock
    private MatchService matchService;

    @Mock
    private UserService userService;

    private MatchController matchController;

    @BeforeEach
    void setUp() {
        matchController = new MatchController(matchService, userService);
    }

    @Test
    void createMatch_shouldResolveAuthenticatedUserFromPrincipal() {
        UserDetails userDetails = mock(UserDetails.class);
        CreateMatchRequest request = new CreateMatchRequest(100L);
        MatchDTO expected = new MatchDTO(
                1L, MatchStatus.WAITING, null, null, null, null, 100L, null, null, null
        );

        when(userDetails.getUsername()).thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com"))
                .thenReturn(new UserDTO(10L, "player", "player@example.com", true, LocalDateTime.now()));
        when(matchService.createMatch(10L, request)).thenReturn(expected);

        MatchDTO result = matchController.createMatch(userDetails, request).getBody();

        assertEquals(expected, result);
        verify(userService).findByEmail("player@example.com");
        verify(matchService).createMatch(10L, request);
    }

    @Test
    void joinMatch_shouldResolveAuthenticatedUserFromPrincipal() {
        UserDetails userDetails = mock(UserDetails.class);
        JoinMatchRequest request = new JoinMatchRequest(200L);
        MatchDTO expected = new MatchDTO(
                1L, MatchStatus.WAITING, null, null, null, null, 100L, 200L, null, null
        );

        when(userDetails.getUsername()).thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com"))
                .thenReturn(new UserDTO(10L, "player", "player@example.com", true, LocalDateTime.now()));
        when(matchService.joinMatch(1L, 10L, request)).thenReturn(expected);

        MatchDTO result = matchController.joinMatch(1L, userDetails, request).getBody();

        assertEquals(expected, result);
        verify(userService).findByEmail("player@example.com");
        verify(matchService).joinMatch(1L, 10L, request);
    }

    @Test
    void createMatch_shouldRejectMissingAuthenticatedUser() {
        CreateMatchRequest request = new CreateMatchRequest(100L);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> matchController.createMatch(null, request)
        );

        assertEquals("Authenticated user is required to manage matches.", exception.getMessage());
    }
}
