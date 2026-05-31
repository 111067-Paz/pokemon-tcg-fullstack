package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for card management.
 * Provides endpoints for searching cards and importing new card sets.
 */
@RestController
@RequestMapping("/api/cards")
@AllArgsConstructor
@Tag(name = "Cards", description = "Card catalog management endpoints")
public class CardController {

    /**
     * Card cache service for card operations.
     */
    private final CardCacheService cardCacheService;

    /**
     * Import cards from Pokemon TCG API for a given set.
     *
     * @param setCode the set code to import (e.g., "xy1")
     * @return ResponseEntity with success message
     */
    @PostMapping("/import/{setCode}")
    @Operation(summary = "Import cards from pokemontcg.io", 
               description = "Fetches cards from Pokemon TCG API for a specific set and stores them locally")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", 
                    description = "Cards imported successfully",
                    content = @Content(schema = @Schema(implementation = String.class))),
        @ApiResponse(responseCode = "500", 
                    description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    public ResponseEntity<String> importCards(@PathVariable String setCode) {
        cardCacheService.loadCardsFromApi(setCode);
        return ResponseEntity.ok("Cards imported successfully for set: " + setCode);
    }

    /**
     * Get all cards with optional filtering.
     *
     * @param setCode optional set code filter
     * @param name optional card name filter (case-insensitive)
     * @param supertype optional supertype filter
     * @return ResponseEntity with list of CardDTOs
     */
     @GetMapping
     @Operation(summary = "Get all or search cards", 
                description = "Retrieves all cards from local cache, with optional filtering by name, set code, supertype, energy type, or stage")
     @ApiResponses(value = {
         @ApiResponse(responseCode = "200", 
                     description = "Successfully retrieved cards",
                     content = @Content(schema = @Schema(implementation = CardDTO.class))),
         @ApiResponse(responseCode = "500", 
                     description = "Internal server error",
                     content = @Content(schema = @Schema(implementation = ErrorApi.class)))
     })
     public ResponseEntity<List<CardDTO>> getCards(
         @RequestParam(required = false) String setCode,
         @RequestParam(required = false) String name,
         @RequestParam(required = false) CardSupertype supertype,
         @RequestParam(required = false) EnergyType energyType,
         @RequestParam(required = false) PokemonStage stage) {
 
         CardSearchRequest request = CardSearchRequest.builder()
             .setCode(setCode)
             .name(name)
             .supertype(supertype)
             .energyType(energyType)
             .stage(stage)
             .build();
 
         List<CardDTO> cards = cardCacheService.findAll(request);
         return ResponseEntity.ok(cards);
     }

    /**
     * Get a specific card by UUID.
     *
     * @param id the card UUID
     * @return ResponseEntity with CardDTO
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get card by ID", 
               description = "Retrieves a specific card by its UUID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", 
                    description = "Card found",
                    content = @Content(schema = @Schema(implementation = CardDTO.class))),
        @ApiResponse(responseCode = "404", 
                    description = "Card not found",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
        @ApiResponse(responseCode = "500", 
                    description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    public ResponseEntity<CardDTO> getCard(@PathVariable UUID id) {
        CardDTO card = cardCacheService.findById(id);
        return ResponseEntity.ok(card);
    }
}
