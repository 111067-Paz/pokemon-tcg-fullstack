package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.services.match.MatchSetupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for game setup operations.
 * Handles readiness signaling before a match begins.
 */
@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
@Tag(name = "Game Setup", description = "Operations for the match setup phase (readiness)")
public class GameStateController {

    private final MatchSetupService matchSetupService;
    private final UserService userService;

    /**
     * Marks the authenticated player as ready to start the match.
     * When both players have called this endpoint, the backend automatically
     * initializes the game state and transitions the match to ACTIVE,
     * broadcasting the initial game state to both players via WebSocket.
     *
     * @param matchId     the match ID
     * @param userDetails the authenticated user from Spring Security
     * @return 204 No Content on success
     */
    @PostMapping("/{matchId}/setup/ready")
    @Operation(
            summary = "Mark player as ready",
            description = "Signals that the authenticated player is ready to start the match. " +
                    "When both players mark ready, the game is initialized automatically."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Ready status recorded successfully"),
            @ApiResponse(responseCode = "400", description = "Player is not in this match or match is not in SETUP status"),
            @ApiResponse(responseCode = "404", description = "Match not found")
    })
    public ResponseEntity<Void> setReady(
            @PathVariable Long matchId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long playerId = resolveAuthenticatedUserId(userDetails);
        matchSetupService.setPlayerReady(matchId, playerId);
        return ResponseEntity.noContent().build();
    }

    private Long resolveAuthenticatedUserId(UserDetails userDetails) {
        if (userDetails == null) {
            throw new IllegalArgumentException("Authenticated user is required.");
        }
        return userService.findByEmail(userDetails.getUsername()).id();
    }
}
