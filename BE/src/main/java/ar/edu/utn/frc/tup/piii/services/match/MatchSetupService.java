package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.setup.GameSetupService;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import ar.edu.utn.frc.tup.piii.mappers.CardDtoMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


/**
 * Orchestrates the match setup flow: tracks player readiness and
 * initializes the game when both players are ready.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MatchSetupService {

    private final MatchRepository matchRepository;
    private final GameSetupService gameSetupService;
    private final GamePersistenceService gamePersistenceService;
    private final WebSocketEventPublisher webSocketEventPublisher;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;
    private final CardDtoMapper cardDtoMapper;

    /**
     * Marks a player as ready. If both players are ready, initializes the game
     * state and transitions the match to ACTIVE, broadcasting the initial
     * game state to both players via WebSocket.
     *
     * @param matchId  the match ID
     * @param playerId the player ID marking themselves as ready
     */
    @Transactional
    public void setPlayerReady(Long matchId, Long playerId) {
        MatchEntity match = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException(matchId));

        if (match.getStatus() != MatchStatus.SETUP) {
            throw new IllegalStateException("Match " + matchId + " is not in SETUP status. Current: " + match.getStatus());
        }

        Long p1Id = match.getPlayer1() != null ? match.getPlayer1().getId() : null;
        Long p2Id = match.getPlayer2() != null ? match.getPlayer2().getId() : null;

        if (playerId.equals(p1Id)) {
            match.setPlayer1Ready(true);
            log.info("[MatchSetup] Player 1 ({}) marked as ready in match {}", playerId, matchId);
        } else if (playerId.equals(p2Id)) {
            match.setPlayer2Ready(true);
            log.info("[MatchSetup] Player 2 ({}) marked as ready in match {}", playerId, matchId);
        } else {
            throw new IllegalArgumentException("Player " + playerId + " is not a participant in match " + matchId);
        }

        // Broadcast the ready status update to both players via the public lobby topic
        broadcastReadyUpdate(matchId, match.isPlayer1Ready(), match.isPlayer2Ready());

        // Check if both players are ready to start the game
        if (match.isPlayer1Ready() && match.isPlayer2Ready()) {
            log.info("[MatchSetup] Both players ready in match {}. Initializing game...", matchId);
            initializeAndStartGame(match, p1Id, p2Id);
        }

        matchRepository.save(match);
    }

    /**
     * Broadcasts a PLAYER_READY event to the public match topic so both clients
     * can update their lobby UI in real time.
     */
    private void broadcastReadyUpdate(Long matchId, boolean p1Ready, boolean p2Ready) {
        Object event = Map.of(
                "type", "PLAYER_READY",
                "matchId", matchId,
                "player1Ready", p1Ready,
                "player2Ready", p2Ready
        );
        messagingTemplate.convertAndSend("/topic/matches/" + matchId, event);
    }

    /**
     * Initializes the game state using GameSetupService, persists the first snapshot,
     * transitions the match to MULLIGAN_PENDING (or ACTIVE), and pushes the initial game state to both players.
     */
    private void initializeAndStartGame(MatchEntity match, Long p1Id, Long p2Id) {
        List<CardDTO> p1Deck = expandDeck(match.getDeck1());
        List<CardDTO> p2Deck = expandDeck(match.getDeck2());

        // Run the initial game setup (coin flip, shuffle, deal 7 cards, check mulligans)
        GameState initialState = gameSetupService.initializeDecksAndDraw(match.getId(), p1Id, p1Deck, p2Id, p2Deck);

        // Persist the initial snapshot
        String snapshotJson;
        try {
            snapshotJson = objectMapper.writeValueAsString(initialState);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize initial game state", e);
        }
        gamePersistenceService.saveSnapshot(match.getId(), snapshotJson);

        // Transition match to SETUP or ACTIVE depending on initial game state status
        MatchStatus initialMatchStatus = switch (initialState.getStatus()) {
            case WAITING -> MatchStatus.WAITING;
            case SETUP, COIN_FLIP_PENDING, MULLIGAN_PENDING, SETUP_PLACEMENT -> MatchStatus.SETUP;
            case ACTIVE -> MatchStatus.ACTIVE;
            case FINISHED -> MatchStatus.FINISHED;
        };
        match.setStatus(initialMatchStatus);
        log.info("[MatchSetup] Match {} transitioned to {}", match.getId(), initialMatchStatus);

        // Broadcast initial game state and GAME_STARTED event to both players via WebSocket
        List<GameEvent> startEvents = List.of(new GameEvent("GAME_STARTED", "The game has started!", null));
        webSocketEventPublisher.publishGameResult(match.getId(), initialState, startEvents);
    }

    /**
     * Expands a Deck entity's DeckCard list into a flat 60-card list of CardDTO,
     * repeating each card according to its quantity.
     */
    private List<CardDTO> expandDeck(Deck deck) {
        if (deck == null) {
            throw new GameNotFoundException("Deck is null — cannot expand for game setup");
        }

        List<CardDTO> expanded = new ArrayList<>();
        for (DeckCard dc : deck.getCards()) {
            Card card = dc.getCard();
            if (card == null) continue;
            CardDTO dto = cardDtoMapper.toDTO(card);
            for (int i = 0; i < dc.getQuantity(); i++) {
                expanded.add(dto);
            }
        }
        return expanded;
    }
}
