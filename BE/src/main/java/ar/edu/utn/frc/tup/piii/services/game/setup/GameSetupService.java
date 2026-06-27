package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.TurnFlags;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Orchestrator service for the initial game setup.
 * Handles deck shuffling, initial draw, mulligans, prize separation, and first player determination.
 */
@Service
@RequiredArgsConstructor
public class GameSetupService {

    private final MatchCoinFlipService coinFlipService;
    private final MulliganService mulliganService;
    private final TurnManager turnManager;

    /**
     * Sets up a new game state for a match (legacy synchronous method).
     * Resolves mulligans in a loop and auto-places the first Basic Pokemon as Active for
     * both players, finishing in ACTIVE. The real interactive flow uses the staged methods
     * (initializeDecksAndDraw + applyPlacement) so each player chooses their own Active/Bench.
     */
    public GameState setupGame(Long matchId, Long p1Id, List<CardDTO> p1Deck, Long p2Id, List<CardDTO> p2Deck) {
        GameState gameState = initializeDecksAndDraw(matchId, p1Id, p1Deck, p2Id, p2Deck);
        while (gameState.getStatus() == GameStatus.MULLIGAN_PENDING) {
            if (mulliganService.needsMulligan(gameState.getPlayer1State())) {
                mulliganService.applyMulligan(gameState.getPlayer1State(), gameState.getPlayer2State());
            }
            if (mulliganService.needsMulligan(gameState.getPlayer2State())) {
                mulliganService.applyMulligan(gameState.getPlayer2State(), gameState.getPlayer1State());
            }
            if (!mulliganService.needsMulligan(gameState.getPlayer1State()) && !mulliganService.needsMulligan(gameState.getPlayer2State())) {
                gameState.setStatus(GameStatus.SETUP_PLACEMENT);
            }
        }
        if (gameState.getStatus() == GameStatus.SETUP_PLACEMENT) {
            promoteFirstBasicToActive(gameState.getPlayer1State(), gameState.getTurnNumber());
            promoteFirstBasicToActive(gameState.getPlayer2State(), gameState.getTurnNumber());
            finalizeSetup(gameState);
        }
        return gameState;
    }

    /**
     * Initializes the player decks, draws 7 initial cards for each player,
     * performs the starting coin flip, and transitions to either MULLIGAN_PENDING or ACTIVE.
     */
    public GameState initializeDecksAndDraw(Long matchId, Long p1Id, List<CardDTO> p1Deck, Long p2Id, List<CardDTO> p2Deck) {
        GameState gameState = new GameState();
        gameState.setMatchId(matchId);
        gameState.setTurnNumber(1);
        gameState.setTurnPhase(TurnPhase.DRAW); // Initial phase
        gameState.setTurnFlags(new TurnFlags());
        gameState.setFirstTurnOfGame(true);

        // 1. Initialize Player States
        PlayerState player1 = createPlayerState(p1Id, p1Deck);
        PlayerState player2 = createPlayerState(p2Id, p2Deck);
        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);

        // 2. Initial Draw (7 cards each)
        drawInitialCards(player1);
        drawInitialCards(player2);

        // 3. Determine Starting Player (RF-01a) - Coin flip moved to finalizeSetup

        // 4. Decide next stage: mulligan if needed, otherwise wait for interactive placement
        if (!mulliganService.needsMulligan(player1) && !mulliganService.needsMulligan(player2)) {
            gameState.setStatus(GameStatus.SETUP_PLACEMENT);
        } else {
            gameState.setStatus(GameStatus.MULLIGAN_PENDING);
        }

        return gameState;
    }

    /**
     * Applies a player's interactive setup placement: moves the chosen Basic Pokemon from the
     * hand to the Active slot and the chosen Basics to the Bench. When BOTH players have placed
     * their Active Pokemon, prizes are dealt and the game transitions to ACTIVE.
     */
    public void applyPlacement(GameState gameState, Long playerId, String activeCardId, List<String> benchCardIds) {
        PlayerState player = getPlayerState(gameState, playerId);
        int turnEntered = gameState.getTurnNumber();

        CardInstance activeCard = removeFromHand(player, activeCardId)
                .orElseThrow(() -> new IllegalStateException("Active card not found in hand: " + activeCardId));
        player.setActivePokemon(buildPokemonInPlay(activeCard, turnEntered, true));

        if (benchCardIds != null) {
            for (String benchId : benchCardIds) {
                removeFromHand(player, benchId).ifPresent(card ->
                        player.getBench().add(buildPokemonInPlay(card, turnEntered, false)));
            }
        }

        // Both players have placed their Active Pokemon -> deal prizes and start the game
        if (gameState.getPlayer1State().getActivePokemon() != null
                && gameState.getPlayer2State().getActivePokemon() != null) {
            finalizeSetup(gameState);
        }
    }

    /**
     * Finalizes the game setup: separates prize cards for both players and transitions the
     * game status to ACTIVE. Active/Bench placement is handled separately (applyPlacement or,
     * for the legacy synchronous flow, promoteFirstBasicToActive).
     */
    public void finalizeSetup(GameState gameState) {
        PlayerState player1 = gameState.getPlayer1State();
        PlayerState player2 = gameState.getPlayer2State();

        // RF-01a: bonus cards accrued from the opponent's mulligans are drawn only now,
        // once both players have placed their Active Pokemon, before prizes are dealt.
        mulliganService.grantPendingBonusDraws(player1);
        mulliganService.grantPendingBonusDraws(player2);

        separatePrizeCards(player1);
        separatePrizeCards(player2);

        // Determine Starting Player (RF-01a) at the end of setup
        ar.edu.utn.frc.tup.piii.enums.CoinFlipResult flipResult = coinFlipService.flip();
        gameState.setCoinFlipResult(flipResult.name());
        if (flipResult == ar.edu.utn.frc.tup.piii.enums.CoinFlipResult.HEADS) {
            gameState.setActivePlayerId(player1.getUserId());
        } else {
            gameState.setActivePlayerId(player2.getUserId());
        }

        gameState.setStatus(GameStatus.ACTIVE);
        turnManager.startTurn(gameState);
    }

    private PlayerState getPlayerState(GameState state, Long playerId) {
        if (Objects.equals(state.getPlayer1State().getUserId(), playerId)) {
            return state.getPlayer1State();
        }
        return state.getPlayer2State();
    }

    private Optional<CardInstance> removeFromHand(PlayerState player, String cardIdStr) {
        if (cardIdStr == null) {
            return Optional.empty();
        }
        try {
            UUID id = UUID.fromString(cardIdStr);
            Optional<CardInstance> found = player.getHand().stream()
                    .filter(c -> Objects.equals(c.getInstanceId(), id))
                    .findFirst();
            found.ifPresent(c -> player.getHand().remove(c));
            return found;
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private PokemonInPlay buildPokemonInPlay(CardInstance card, int turnEntered, boolean active) {
        PokemonInPlay pip = new PokemonInPlay();
        pip.setInPlayId(UUID.randomUUID());
        pip.setBaseCard(card);
        pip.setCurrentHp(card.getCardDefinition().getHp() != null ? card.getCardDefinition().getHp() : 60);
        pip.setDamageCounters(0);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setConditions(new java.util.HashSet<>());
        pip.setTurnEnteredPlay(turnEntered);
        pip.setActive(active);
        return pip;
    }

    private void promoteFirstBasicToActive(PlayerState player, int turnEntered) {
        CardInstance basicPokemon = player.getHand().stream()
                .filter(card -> card.getCardDefinition() != null &&
                        CardSupertype.POKEMON == card.getCardDefinition().getSupertype() &&
                        card.getCardDefinition().getSubtypes() != null &&
                        card.getCardDefinition().getSubtypes().stream().anyMatch(s -> "Basic".equalsIgnoreCase(s)))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Player hand has no Basic Pokemon after Mulligan!"));

        player.getHand().remove(basicPokemon);
        player.setActivePokemon(buildPokemonInPlay(basicPokemon, turnEntered, true));
    }

    private PlayerState createPlayerState(Long userId, List<CardDTO> deckContent) {
        PlayerState playerState = new PlayerState();
        playerState.setUserId(userId);
        
        // Shuffle the full deck before putting it into the Deque
        List<CardDTO> shuffledDeck = new ArrayList<>(deckContent);
        Collections.shuffle(shuffledDeck);
        
        shuffledDeck.forEach(card -> playerState.getDeck().addLast(new CardInstance(UUID.randomUUID(), card)));
        
        return playerState;
    }

    private void drawInitialCards(PlayerState player) {
        for (int i = 0; i < 7 && !player.getDeck().isEmpty(); i++) {
            player.getHand().add(player.getDeck().pollFirst());
        }
    }

    private void separatePrizeCards(PlayerState player) {
        for (int i = 0; i < 6 && !player.getDeck().isEmpty(); i++) {
            player.getPrizeCards().add(player.getDeck().pollFirst());
        }
    }
}
