package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.game.action.DrawCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.game.action.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.GameSnapshotEntity;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameSnapshotRepository;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.services.GameLogService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.action.DrawCard;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameResult;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
class MatchConcurrencyIntegrationTest {

    @Autowired
    private MatchPlayService matchPlayService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DeckRepository deckRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private GameSnapshotRepository gameSnapshotRepository;

    @MockitoBean
    private GameEngine gameEngine;

    @MockitoBean
    private GameLogService gameLogService;

    @MockitoBean
    private WebSocketEventPublisher webSocketEventPublisher;

    private Long matchId;
    private Long playerId;

    @BeforeEach
    void setUp() {
        gameSnapshotRepository.deleteAll();
        matchRepository.deleteAll();
        deckRepository.deleteAll();
        userRepository.deleteAll();

        User player = new User("player1", "player1@test.com", "hash");
        player = userRepository.save(player);

        Deck deck = new Deck("Deck 1", "Test deck", player);
        deck = deckRepository.save(deck);

        MatchEntity match = new MatchEntity();
        match.setStatus(MatchStatus.WAITING);
        match.setPlayer1(player);
        match.setDeck1(deck);
        match = matchRepository.saveAndFlush(match);

        GameSnapshotEntity snapshot = new GameSnapshotEntity();
        snapshot.setMatchId(match.getId());
        snapshot.setSnapshotData("{\"matchId\":" + match.getId() + ",\"turnNumber\":1}");
        gameSnapshotRepository.saveAndFlush(snapshot);

        matchId = match.getId();
        playerId = player.getId();
    }

    @Test
    void executePlayerAction_shouldLockMatchAndAppendNewSnapshot_whenRequestsRace() throws Exception {
        GameState updatedState = new GameState();
        updatedState.setMatchId(matchId);
        updatedState.setTurnNumber(2);

        GameResult dummyResult = new GameResult(updatedState, List.of());
        when(gameEngine.processAction(any(), any(), any())).thenReturn(dummyResult);

        GameActionRequest request = mock(DrawCardRequest.class);
        GameAction action = mock(DrawCard.class);
        when(request.toAction()).thenReturn(action);

        CyclicBarrier startGate = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Callable<Void>> tasks = new ArrayList<>();

        for (int i = 0; i < 2; i++) {
            tasks.add(() -> {
                startGate.await();
                matchPlayService.executePlayerAction(matchId, playerId, request);
                return null;
            });
        }

        List<Future<Void>> futures = executor.invokeAll(tasks);
        executor.shutdown();

        int successCount = 0;
        int failureCount = 0;
        Throwable failureCause = null;

        for (Future<Void> future : futures) {
            try {
                future.get();
                successCount++;
            } catch (Exception ex) {
                failureCount++;
                failureCause = ex.getCause();
            }
        }

        assertEquals(1, successCount);
        assertEquals(1, failureCount);
        assertNotNull(failureCause);
        assertTrue(hasOptimisticFailure(failureCause),
                "Expected optimistic locking failure but got: " + failureCause.getClass().getName());

        assertEquals(2L, gameSnapshotRepository.count());

        MatchEntity persistedMatch = matchRepository.findById(matchId).orElseThrow();
        assertEquals(1, persistedMatch.getVersion());

        Optional<GameSnapshotEntity> latestSnapshot = gameSnapshotRepository.findLatestByMatchId(matchId);
        assertTrue(latestSnapshot.isPresent());
        assertTrue(latestSnapshot.get().getSnapshotData().contains("\"turnNumber\":2"));
    }

    private boolean hasOptimisticFailure(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String name = current.getClass().getName();
            if (name.contains("Optimistic") || name.contains("Concurrency")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
