package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.*;
import ar.edu.utn.frc.tup.piii.dtos.response.MatchHistoryEntryDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.exceptions.PlayerAlreadyInMatchException;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchPlayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MatchControllerTest {

    @Mock
    private MatchService matchService;

    @Mock
    private UserService userService;

    @Mock
    private GameLogService gameLogService;

    @Mock
    private MatchPlayService matchPlayService;

    private MatchController matchController;

    @BeforeEach
    void setUp() {
        matchController = new MatchController(matchService, userService, gameLogService, matchPlayService);
    }

    @Test
    void createMatch_shouldResolveAuthenticatedUserFromPrincipal() {
        UserDetails userDetails = mock(UserDetails.class);
        CreateMatchRequest request = new CreateMatchRequest(100L, null);
        MatchDTO expected = new MatchDTO(
                1L, MatchStatus.WAITING, null, null, null, null, 100L, null, false, false, null, null, null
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
                1L, MatchStatus.WAITING, null, null, null, null, 100L, 200L, false, false, null, null, null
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
        CreateMatchRequest request = new CreateMatchRequest(100L, null);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> matchController.createMatch(null, request)
        );

        assertEquals("Authenticated user is required to manage matches.", exception.getMessage());
    }

    @Test
    void getMatchEvents_shouldReturnGameLogEntries() {
        Long matchId = 1L;
        MatchDTO matchDTO = new MatchDTO(
                matchId, MatchStatus.ACTIVE, null, null, null, null, 100L, 200L, false, false, null, null, null
        );
        GameLogEntryDTO logEntry1 = new GameLogEntryDTO(
                1L, matchId, 1, GameActionType.DRAW_CARD, 100L, "{}", "Drew a card", LocalDateTime.now()
        );
        GameLogEntryDTO logEntry2 = new GameLogEntryDTO(
                2L, matchId, 1, GameActionType.PLAY_BASIC_POKEMON, 100L, "{}", "Played Basic Pokemon", LocalDateTime.now()
        );
        List<GameLogEntryDTO> expectedLogs = List.of(logEntry1, logEntry2);

        when(matchService.getMatch(matchId)).thenReturn(matchDTO);
        when(gameLogService.getLogsForMatch(matchId)).thenReturn(expectedLogs);

        List<GameLogEntryDTO> result = matchController.getMatchEvents(matchId).getBody();

        assertEquals(expectedLogs, result);
        assertEquals(2, result.size());
        verify(matchService).getMatch(matchId);
        verify(gameLogService).getLogsForMatch(matchId);
    }

    @Test
    void getMatchEvents_shouldReturnEmptyListWhenNoLogsExist() {
        Long matchId = 1L;
        MatchDTO matchDTO = new MatchDTO(
                matchId, MatchStatus.SETUP, null, null, null, null, 100L, null, false, false, null, null, null
        );

        when(matchService.getMatch(matchId)).thenReturn(matchDTO);
        when(gameLogService.getLogsForMatch(matchId)).thenReturn(List.of());

        List<GameLogEntryDTO> result = matchController.getMatchEvents(matchId).getBody();

        assertEquals(0, result.size());
        verify(matchService).getMatch(matchId);
        verify(gameLogService).getLogsForMatch(matchId);
    }

    @Test
    void joinMatch_shouldThrowExceptionWhenPlayer1TriesToJoinOwnMatch() {
        UserDetails userDetails = mock(UserDetails.class);
        JoinMatchRequest request = new JoinMatchRequest(200L);
        Long matchId = 1L;
        Long player1Id = 10L;

        when(userDetails.getUsername()).thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com"))
                .thenReturn(new UserDTO(player1Id, "player", "player@example.com", true, LocalDateTime.now()));
        when(matchService.joinMatch(matchId, player1Id, request))
                .thenThrow(new PlayerAlreadyInMatchException(player1Id, matchId));

        PlayerAlreadyInMatchException exception = assertThrows(
                PlayerAlreadyInMatchException.class,
                () -> matchController.joinMatch(matchId, userDetails, request)
        );

        assertEquals("Player with ID: 10 is already in match with ID: 1", exception.getMessage());
        verify(userService).findByEmail("player@example.com");
        verify(matchService).joinMatch(matchId, player1Id, request);
    }

    @Test
    void getAvailableMatches_shouldReturnList() {
        LobbyMatchDTO lobbyMatchDTO = new LobbyMatchDTO(1L, MatchStatus.WAITING, 10L, "Host", LocalDateTime.now(), null);
        List<LobbyMatchDTO> expected = List.of(lobbyMatchDTO);
        when(matchService.getAvailableMatches()).thenReturn(expected);

        ResponseEntity<List<LobbyMatchDTO>> response = matchController.getAvailableMatches();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(matchService).getAvailableMatches();
    }

    @Test
    void getMatch_shouldReturnMatch() {
        Long matchId = 1L;
        MatchDTO expected = new MatchDTO(matchId, MatchStatus.ACTIVE, null, null, null, null, 100L, 200L, false, false, null, null, null);
        when(matchService.getMatch(matchId)).thenReturn(expected);

        ResponseEntity<MatchDTO> response = matchController.getMatch(matchId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(matchService).getMatch(matchId);
    }

    @Test
    void getMatchHistory_shouldResolveAuthenticatedUserAndReturnHistory() {
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com"))
                .thenReturn(new UserDTO(10L, "player", "player@example.com", true, LocalDateTime.now()));
        List<MatchHistoryEntryDTO> expected = List.of(MatchHistoryEntryDTO.builder()
                .matchId(1L)
                .opponentUsername("rival")
                .result(MatchHistoryEntryDTO.MatchResult.WON)
                .victoryType(VictoryType.PRIZES)
                .finishedAt(LocalDateTime.now())
                .build());
        when(matchService.getMatchHistory(10L)).thenReturn(expected);

        List<MatchHistoryEntryDTO> result = matchController.getMatchHistory(userDetails).getBody();

        assertEquals(expected, result);
        verify(matchService).getMatchHistory(10L);
    }

    @Test
    void getMatchHistory_routesToHistoryEndpointInsteadOfGetMatchById() throws Exception {
        // Regression guard: GET /api/matches/{id} and GET /api/matches/history are
        // both registered on this controller. If Spring ever matched "history" as
        // the {id} path variable instead of the literal /history route, getMatch
        // would receive a non-numeric id and the request would 400 instead of
        // reaching getMatchHistory.
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mock(UserDetails.class), null));
        when(((UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).getUsername())
                .thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com"))
                .thenReturn(new UserDTO(10L, "player", "player@example.com", true, LocalDateTime.now()));
        when(matchService.getMatchHistory(10L)).thenReturn(List.of());

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(matchController)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();

        try {
            mockMvc.perform(get("/api/matches/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        } finally {
            SecurityContextHolder.clearContext();
        }

        verify(matchService).getMatchHistory(10L);
        verify(matchService, org.mockito.Mockito.never()).getMatch(anyLong());
    }

    @Test
    void deleteMatch_shouldCallServiceAndReturnNoContent() {
        Long matchId = 1L;
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com")).thenReturn(new UserDTO(10L, "player", "player@example.com", true, LocalDateTime.now()));

        ResponseEntity<Void> response = matchController.deleteMatch(matchId, userDetails);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(matchService).deleteMatch(matchId, 10L);
    }

    @Test
    void getCurrentMatches_shouldCallServiceAndReturnMatches() {
        UserDetails userDetails = mock(UserDetails.class);
        MatchDTO activeMatch = new MatchDTO(
                2L, MatchStatus.ACTIVE, 10L, "player1", 11L, "player2", 1L, 2L, true, true, null, null, null
        );

        when(userDetails.getUsername()).thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com"))
                .thenReturn(new UserDTO(10L, "player", "player@example.com", true, LocalDateTime.now()));
        when(matchService.getCurrentMatches(10L)).thenReturn(List.of(activeMatch));

        ResponseEntity<List<MatchDTO>> response = matchController.getCurrentMatches(userDetails);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals(2L, response.getBody().get(0).id());
        assertEquals(MatchStatus.ACTIVE, response.getBody().get(0).status());
        
        verify(matchService).getCurrentMatches(10L);
    }

    @Test
    void surrenderMatch_shouldCallServiceAndReturnOk() {
        Long matchId = 1L;
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("player@example.com");
        when(userService.findByEmail("player@example.com")).thenReturn(new UserDTO(10L, "player", "player@example.com", true, LocalDateTime.now()));

        ResponseEntity<Void> response = matchController.surrenderMatch(matchId, userDetails);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(matchPlayService).executePlayerAction(eq(matchId), eq(10L), any(ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest.class));
    }
}

