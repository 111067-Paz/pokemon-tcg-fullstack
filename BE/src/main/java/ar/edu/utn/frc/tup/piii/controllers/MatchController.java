package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.CreateMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.GameLogEntryDTO;
import ar.edu.utn.frc.tup.piii.dtos.JoinMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.MatchHistoryEntryDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchPlayService;
import ar.edu.utn.frc.tup.piii.dtos.game.action.SurrenderRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for managing matches.
 * 
 * <p>Handles all HTTP requests related to match operations including
 * creating matches, joining matches, and retrieving match information.</p>
 */
@RestController
@RequestMapping("/api/matches")
@Tag(name = "Matches", description = "Operations related to Pokemon TCG matches")
public class MatchController {

    private final MatchService matchService;
    private final UserService userService;
    private final GameLogService gameLogService;
    private final MatchPlayService matchPlayService;

    public MatchController(MatchService matchService, UserService userService, GameLogService gameLogService, MatchPlayService matchPlayService) {
        this.matchService = matchService;
        this.userService = userService;
        this.gameLogService = gameLogService;
        this.matchPlayService = matchPlayService;
    }

    /**
     * Create a new match.
     *
     * @param request the create match request
     * @return the created match DTO
     */
    @PostMapping
    @Operation(summary = "Create a new match", description = "Creates a new match with the specified deck")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Match created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<MatchDTO> createMatch(@AuthenticationPrincipal UserDetails userDetails,
                                                @Valid @RequestBody CreateMatchRequest request) {
        Long userId = resolveAuthenticatedUserId(userDetails);
        MatchDTO match = matchService.createMatch(userId, request);
        return new ResponseEntity<>(match, HttpStatus.CREATED);
    }

    /**
     * Join an existing match.
     *
     * @param id the match ID
     * @param request the join match request
     * @return the updated match DTO
     */
    @PostMapping("/{id}/join")
    @Operation(summary = "Join an existing match", description = "Joins an existing match with the specified deck")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Match joined successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Match not found"),
            @ApiResponse(responseCode = "409", description = "Match is full or unavailable")
    })
    public ResponseEntity<MatchDTO> joinMatch(@PathVariable Long id,
                                              @AuthenticationPrincipal UserDetails userDetails,
                                              @Valid @RequestBody JoinMatchRequest request) {
        Long userId = resolveAuthenticatedUserId(userDetails);
        MatchDTO match = matchService.joinMatch(id, userId, request);
        return ResponseEntity.ok(match);
    }

    /**
     * Get all available matches in the lobby.
     *
     * @return list of available matches
     */
    @GetMapping
    @Operation(summary = "Get available matches", description = "Retrieves all available matches that can be joined")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved available matches")
    })
    public ResponseEntity<List<LobbyMatchDTO>> getAvailableMatches() {
        List<LobbyMatchDTO> matches = matchService.getAvailableMatches();
        return ResponseEntity.ok(matches);
    }

    /**
     * Get match details by ID.
     *
     * @param id the match ID
     * @return the match DTO
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get match details", description = "Retrieves details of a specific match by ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved match details"),
            @ApiResponse(responseCode = "404", description = "Match not found")
    })
    public ResponseEntity<MatchDTO> getMatch(@PathVariable Long id) {
        MatchDTO match = matchService.getMatch(id);
        return ResponseEntity.ok(match);
    }

    /**
     * Get match events by ID.
     *
     * @param id the match ID
     * @return list of game events for the match
     */
    @GetMapping("/{id}/events")
    @Operation(summary = "Get match events", description = "Retrieves the event log for a specific match")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved match events"),
            @ApiResponse(responseCode = "404", description = "Match not found")
    })
    public ResponseEntity<List<GameLogEntryDTO>> getMatchEvents(@PathVariable Long id) {
        // Verify that the match exists
        matchService.getMatch(id);
        
        // Retrieve all game logs for this match
        List<GameLogEntryDTO> logs = gameLogService.getLogsForMatch(id);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get the authenticated user's finished match history.
     *
     * @param userDetails the authenticated user
     * @return the user's match history, most recent first
     */
    @GetMapping("/history")
    @Operation(summary = "Get my match history", description = "Retrieves the authenticated user's finished matches")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved match history")
    })
    public ResponseEntity<List<MatchHistoryEntryDTO>> getMatchHistory(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(matchService.getMatchHistory(userId));
    }

    @GetMapping("/current")
    @Operation(summary = "Get my current matches", description = "Retrieves the authenticated user's active/setup matches")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved current matches")
    })
    public ResponseEntity<List<MatchDTO>> getCurrentMatches(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(matchService.getCurrentMatches(userId));
    }


    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel / Delete match", description = "Deletes a match if only the host is in it")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Match deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request or match has a second player"),
            @ApiResponse(responseCode = "404", description = "Match not found")
    })
    public ResponseEntity<Void> deleteMatch(@PathVariable Long id,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveAuthenticatedUserId(userDetails);
        matchService.deleteMatch(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/surrender")
    @Operation(summary = "Surrender match from Lobby", description = "Allows a player to surrender an active match directly from the Lobby")
    public ResponseEntity<Void> surrenderMatch(@PathVariable Long id,
                                               @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveAuthenticatedUserId(userDetails);
        matchPlayService.executePlayerAction(id, userId, new SurrenderRequest());
        return ResponseEntity.ok().build();
    }

    private Long resolveAuthenticatedUserId(UserDetails userDetails) {
        if (userDetails == null) {
            throw new IllegalArgumentException("Authenticated user is required to manage matches.");
        }

        UserDTO user = userService.findByEmail(userDetails.getUsername());
        return user.id();
    }
}
