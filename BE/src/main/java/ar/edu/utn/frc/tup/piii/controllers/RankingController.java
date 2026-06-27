package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDTO;
import ar.edu.utn.frc.tup.piii.services.RankingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for the global player leaderboard.
 */
@RestController
@RequestMapping("/api/ranking")
@RequiredArgsConstructor
@Tag(name = "Ranking", description = "Global player leaderboard")
public class RankingController {

    private final RankingService rankingService;

    /**
     * Get the global ranking, ordered by win rate.
     *
     * @return the ranked list of players
     */
    @GetMapping
    @Operation(summary = "Get the global ranking", description = "Retrieves players ranked by win rate among those with enough games played")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved the ranking")
    })
    public ResponseEntity<List<RankingEntryDTO>> getRanking() {
        return ResponseEntity.ok(rankingService.getRanking());
    }
}
