package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.game.GameStateDTO;
import ar.edu.utn.frc.tup.piii.services.GameStateService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
public class GameStateController {

    private final GameStateService gameStateService;

    /**
     * Retrieves the safe view of the game state for the requesting player.
     * In a real scenario, the playerId would come from the SecurityContext.
     */
    @GetMapping("/{matchId}/state")
    public ResponseEntity<GameStateDTO> getGameState(@PathVariable Long matchId, @RequestParam Long playerId) {
        // Mocking a state retrieval for now as MatchPlayService is Member 6's responsibility
        // This is just to demonstrate the Phase 4 DTO mapping
        return ResponseEntity.ok().build(); 
    }

    @PostMapping("/{matchId}/setup/ready")
    public ResponseEntity<Void> setReady(@PathVariable Long matchId, @RequestParam Long playerId) {
        // Logic to mark player as ready
        return ResponseEntity.noContent().build();
    }
}
