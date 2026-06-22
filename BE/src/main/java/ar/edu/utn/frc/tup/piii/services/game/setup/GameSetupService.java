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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrator service for the initial game setup.
 * Handles deck shuffling, initial draw, mulligans, prize separation, and first player determination.
 */
@Service
@RequiredArgsConstructor
public class GameSetupService {

    private final CoinFlipService coinFlipService;
    private final MulliganService mulliganService;

    /**
     * Sets up a new game state for a match (legacy method).
     * Replicates the synchronous setup flow by calling the step-by-step methods in a loop.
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
                finalizeSetup(gameState);
            }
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

        // 3. Determine Starting Player (RF-01a)
        ar.edu.utn.frc.tup.piii.enums.CoinFlipResult flipResult = coinFlipService.flip();
        gameState.setCoinFlipResult(flipResult.name());
        if (flipResult == ar.edu.utn.frc.tup.piii.enums.CoinFlipResult.HEADS) {
            gameState.setActivePlayerId(p1Id);
        } else {
            gameState.setActivePlayerId(p2Id);
        }

        // 4. Check if we can proceed directly or if mulligan is needed
        if (!mulliganService.needsMulligan(player1) && !mulliganService.needsMulligan(player2)) {
            finalizeSetup(gameState);
        } else {
            gameState.setStatus(GameStatus.MULLIGAN_PENDING);
        }

        return gameState;
    }

    /**
     * Finalizes the game setup: separates prize cards, auto-promotes the first Basic Pokemon
     * to the Active slot for both players, and transitions the game status to ACTIVE.
     */
    public void finalizeSetup(GameState gameState) {
        PlayerState player1 = gameState.getPlayer1State();
        PlayerState player2 = gameState.getPlayer2State();

        separatePrizeCards(player1);
        separatePrizeCards(player2);

        promoteFirstBasicToActive(player1, gameState.getTurnNumber());
        promoteFirstBasicToActive(player2, gameState.getTurnNumber());

        gameState.setStatus(GameStatus.ACTIVE);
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

        PokemonInPlay pip = new PokemonInPlay();
        pip.setInPlayId(UUID.randomUUID());
        pip.setBaseCard(basicPokemon);
        pip.setCurrentHp(basicPokemon.getCardDefinition().getHp() != null ? basicPokemon.getCardDefinition().getHp() : 60);
        pip.setDamageCounters(0);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setConditions(new java.util.HashSet<>());
        pip.setTurnEnteredPlay(turnEntered);
        pip.setActive(true);

        player.setActivePokemon(pip);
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
