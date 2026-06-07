package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.game.action.DrawCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.game.action.GameActionRequest;
import ar.edu.utn.frc.tup.piii.entities.GameSnapshotEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameSnapshotRepository;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.services.game.engine.GameResult;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
public class MatchConcurrencyIntegrationTest {

    @Autowired
    private MatchPlayService matchPlayService;

    @Autowired
    private GameSnapshotRepository gameSnapshotRepository;

    @MockitoBean
    private GameEngine gameEngine;

    private final Long matchId = 999L;

    @BeforeEach
    public void setUp() {
        gameSnapshotRepository.deleteAll();

        // Setup initial snapshot
        GameSnapshotEntity snapshot = new GameSnapshotEntity();
        snapshot.setMatchId(matchId);
        snapshot.setSnapshotData("{\"matchId\":999,\"turnNumber\":1}");
        gameSnapshotRepository.save(snapshot);
    }

    @Test
    public void testConcurrentPlayerActionsTriggerOptimisticLock() throws Exception {
        // Mock gameEngine to always return a dummy result
        GameState mockUpdatedState = new GameState();
        mockUpdatedState.setMatchId(matchId);
        mockUpdatedState.setTurnNumber(2);
        GameResult dummyResult = new GameResult(mockUpdatedState, List.of());

        when(gameEngine.processAction(any(), any(), any())).thenReturn(dummyResult);

        // Create mock request
        GameActionRequest mockRequest = mock(DrawCardRequest.class);

        // We will fire 2 threads simultaneously to update the same match snapshot
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Callable<Void>> tasks = new ArrayList<>();

        for (int i = 0; i < 2; i++) {
            tasks.add(() -> {
                matchPlayService.executePlayerAction(matchId, 1L, mockRequest);
                return null;
            });
        }

        List<Future<Void>> futures = executor.invokeAll(tasks);
        executor.shutdown();

        int successCount = 0;
        int failureCount = 0;
        Throwable errorCaught = null;

        for (Future<Void> future : futures) {
            try {
                future.get();
                successCount++;
            } catch (Exception e) {
                failureCount++;
                errorCaught = e.getCause();
            }
        }

        // Verify that one transaction succeeded and the other failed due to optimistic locking
        assertTrue(successCount >= 1, "At least one action must succeed");
        assertTrue(failureCount >= 1, "At least one action must fail due to concurrency");

        // Assert that the caught exception is an optimistic locking exception
        assertNotNull(errorCaught, "Should have caught a concurrency error");
        String exceptionName = errorCaught.getClass().getName();
        assertTrue(
                exceptionName.contains("Optimistic") || exceptionName.contains("Concurrency"),
                "Expected optimistic lock or concurrency exception but got: " + exceptionName
        );
    }
}
