package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.validators.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.validators.DeckValidatorService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for deck management and validation endpoints.
 * Base path: /api/decks
 */
@RestController
@RequestMapping("/api/decks")
@RequiredArgsConstructor
public class DeckController {

    private final DeckService deckService;
    private final DeckValidatorService deckValidatorService;
    private final UserService userService;



    // GET /api/decks
    @GetMapping
    public ResponseEntity<List<DeckSummaryDTO>> getAllByOwner(@AuthenticationPrincipal UserDetails userDetails) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(deckService.findAllByOwner(ownerId));
    }
    /**
     * Validates a deck.
     *
     * @param deckId deck identifier
     * @return validation result
     */
    @Operation(summary = "Validate deck")
    @GetMapping("/{deckId}/validate")
    public DeckValidationResult validate(@PathVariable Long deckId,
                                         @AuthenticationPrincipal UserDetails userDetails) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        deckService.findByIdForOwner(deckId, ownerId);
        return deckValidatorService.validate(deckId);
    }

    // GET /api/decks/valid
    @GetMapping("/valid")
    public ResponseEntity<List<DeckSummaryDTO>> getValidByOwner(@AuthenticationPrincipal UserDetails userDetails) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(deckService.findValidDecksByOwner(ownerId));
    }

    // GET /api/decks/{id}
    @GetMapping("/{id}")
    public ResponseEntity<DeckResponse> getById(@PathVariable Long id,
                                                @AuthenticationPrincipal UserDetails userDetails) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(deckService.findByIdForOwner(id, ownerId));
    }

    // POST /api/decks
    @PostMapping
    public ResponseEntity<DeckResponse> create(@AuthenticationPrincipal UserDetails userDetails,
                                               @Valid @RequestBody DeckRequest request) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.status(HttpStatus.CREATED).body(deckService.create(ownerId, request));
    }

    // PUT /api/decks/{id}
    @PutMapping("/{id}")
    public ResponseEntity<DeckResponse> update(@PathVariable Long id,
                                               @AuthenticationPrincipal UserDetails userDetails,
                                               @Valid @RequestBody DeckRequest request) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(deckService.update(id, ownerId, request));
    }

    // POST /api/decks/{id}/cards
    @PostMapping("/{id}/cards")
    public ResponseEntity<DeckResponse> addCard(@PathVariable Long id,
                                                @AuthenticationPrincipal UserDetails userDetails,
                                                @Valid @RequestBody AddCardRequest request) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(deckService.addCard(id, ownerId, request));
    }

    // DELETE /api/decks/{id}/cards/{cardApiId}
    @DeleteMapping("/{id}/cards/{cardApiId}")
    public ResponseEntity<DeckResponse> removeCard(@PathVariable Long id,
                                                   @PathVariable String cardApiId,
                                                   @AuthenticationPrincipal UserDetails userDetails) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        return ResponseEntity.ok(deckService.removeCard(id, ownerId, cardApiId));
    }

    // DELETE /api/decks/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id,
                                       @AuthenticationPrincipal UserDetails userDetails) {
        Long ownerId = resolveAuthenticatedUserId(userDetails);
        deckService.delete(id, ownerId);
        return ResponseEntity.noContent().build();
    }

    private Long resolveAuthenticatedUserId(UserDetails userDetails) {
        if (userDetails == null) {
            throw new IllegalArgumentException("Authenticated user is required to manage decks.");
        }
        UserDTO user = userService.findByEmail(userDetails.getUsername());
        return user.id();
    }
}
