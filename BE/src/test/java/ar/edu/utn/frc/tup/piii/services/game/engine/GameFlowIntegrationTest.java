package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.*;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.action.*;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.setup.MatchCoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.setup.GameSetupService;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@Tag("integration")
@DisplayName("GameFlowIntegrationTest")
public class GameFlowIntegrationTest {

    @Autowired
    private GameEngine gameEngine;

    @Autowired
    private GameSetupService gameSetupService;

    @Autowired
    private MulliganService mulliganService;

    @Autowired
    private KnockoutService knockoutService;

    @Autowired
    private VictoryConditionChecker victoryConditionChecker;

    @MockitoBean
    private MatchCoinFlipService coinFlipService;

    @MockitoBean
    private ar.edu.utn.frc.tup.piii.services.CardCacheService cardCacheService;

    private GameState gameState;

    private final Long p1Id = 1L;
    private final Long p2Id = 2L;

    @BeforeEach
    void setUp() {
        // Mock coin flip to return HEADS
        when(coinFlipService.flip()).thenReturn(CoinFlipResult.HEADS);

        // Standard game state template
        PlayerState p1 = new PlayerState();
        p1.setUserId(p1Id);
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayDeque<>());
        p1.setBench(new ArrayList<>());
        p1.setPrizeCards(new ArrayList<>(List.of(new CardInstance(), new CardInstance())));

        PokemonInPlay activeP1 = new PokemonInPlay();
        activeP1.setInPlayId(UUID.randomUUID());
        activeP1.setConditions(new HashSet<>());
        activeP1.setAttachedEnergies(new ArrayList<>());
        activeP1.setActive(true);
        activeP1.setTurnEnteredPlay(1);
        activeP1.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Pikachu")
                .hp(60)
                .attacks(List.of(new AttackDTO(1L, "Thunder Shock", 20, List.of(EnergyType.COLORLESS), "")))
                .build()));
        activeP1.setCurrentHp(60);
        p1.setActivePokemon(activeP1);

        PlayerState p2 = new PlayerState();
        p2.setUserId(p2Id);
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayDeque<>());
        p2.setBench(new ArrayList<>());
        p2.setPrizeCards(new ArrayList<>(List.of(new CardInstance(), new CardInstance())));

        PokemonInPlay activeP2 = new PokemonInPlay();
        activeP2.setInPlayId(UUID.randomUUID());
        activeP2.setConditions(new HashSet<>());
        activeP2.setAttachedEnergies(new ArrayList<>());
        activeP2.setActive(true);
        activeP2.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Charmander")
                .hp(60)
                .build()));
        activeP2.setCurrentHp(60);
        p2.setActivePokemon(activeP2);

        // Setup 2 cards in P1 deck for normal DRAW phase rob
        p1.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()));
        p1.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()));
        p2.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()));

        gameState = new GameState();
        gameState.setMatchId(99L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);
        gameState.setActivePlayerId(p1Id);
        gameState.setStatus(GameStatus.ACTIVE);
        gameState.setTurnPhase(TurnPhase.DRAW);
        gameState.setTurnNumber(2);
        gameState.setFirstTurnOfGame(false);
        gameState.setTurnFlags(new TurnFlags());
    }

    @Test
    void testMulliganFlow() {
        // Assemble decks
        List<CardDTO> p1Deck = new ArrayList<>();
        // All non-basic cards (Energies)
        for (int i = 0; i < 15; i++) {
            p1Deck.add(CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build());
        }
        
        List<CardDTO> p2Deck = new ArrayList<>();
        // Contain basic Pokemon
        for (int i = 0; i < 15; i++) {
            p2Deck.add(CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).subtypes(List.of("Basic")).hp(60).build());
        }

        // Initialize setup
        GameState initialSetup = gameSetupService.initializeDecksAndDraw(101L, p1Id, p1Deck, p2Id, p2Deck);
        
        // Assertions
        assertEquals(GameStatus.MULLIGAN_PENDING, initialSetup.getStatus());
        assertTrue(mulliganService.needsMulligan(initialSetup.getPlayer1State()));
        assertFalse(mulliganService.needsMulligan(initialSetup.getPlayer2State()));

        // Apply 1 Mulligan for Player 1
        mulliganService.applyMulligan(initialSetup.getPlayer1State(), initialSetup.getPlayer2State());

        // Player 1 mulligan count increased, and Player 2 accrues (but does not yet draw) the extra card.
        // RF-01a: the bonus card is only drawn once both players place their Active Pokemon.
        assertEquals(1, initialSetup.getPlayer1State().getMulliganCount());
        assertEquals(7, initialSetup.getPlayer2State().getHand().size());
        assertEquals(1, initialSetup.getPlayer2State().getPendingMulliganBonusDraws());
        assertEquals(7, initialSetup.getPlayer1State().getHand().size());
    }

    @Test
    void testEvolutionFlow() {
        PlayerState p1 = gameState.getPlayer1State();
        
        // Active Pikachu (Basic) in play
        PokemonInPlay active = p1.getActivePokemon();
        active.setTurnEnteredPlay(1); // Set to past turn to allow evolution
        
        // Add Raichu (Stage 1, evolves from Pikachu) to hand
        UUID raichuId = UUID.randomUUID();
        p1.getHand().add(new CardInstance(raichuId, CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom("Pikachu")
                .hp(90)
                .build()));

        gameState.setTurnPhase(TurnPhase.MAIN);
        long targetId = (long) active.getInPlayId().hashCode();

        // Process evolution
        GameResult result = gameEngine.processAction(gameState, p1Id, new EvolvePokemon(raichuId.toString(), targetId));

        // Assertions
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("EVOLVE_POKEMON")));
        
        PokemonInPlay evolvedActive = result.getUpdatedState().getPlayer1State().getActivePokemon();
        assertNotNull(evolvedActive);
        assertEquals("Raichu", evolvedActive.getBaseCard().getCardDefinition().getName());
        assertEquals(90, evolvedActive.getCurrentHp());
        assertEquals(1, evolvedActive.getPreEvolutions().size());
        assertEquals("Pikachu", evolvedActive.getPreEvolutions().get(0).getCardDefinition().getName());
    }

    @Test
    void testKnockoutFlowThroughAttack() {
        PlayerState p1 = gameState.getPlayer1State();
        PlayerState p2 = gameState.getPlayer2State();

        // Give Pikachu 1 energy so it satisfies "Thunder Shock" requirement (1 Colorless)
        p1.getActivePokemon().getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Lightning Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.COLORLESS)
                .build()));

        // Set target Charmander's HP to 10 left (50 damage counters)
        p2.getActivePokemon().setCurrentHp(10);
        p2.getActivePokemon().setDamageCounters(5);

        gameState.setTurnPhase(TurnPhase.ATTACK);

        // Execute Attack: Thunder Shock (does 20 damage -> reduces Charmander to 0 HP -> Knockout)
        GameResult result = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0));

        // Assertions
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACK_RESOLVED")));

        PlayerState p2After = result.getUpdatedState().getPlayer2State();
        // Defender Active Pokemon is set to null (knocked out) and moved to discard pile
        assertNull(p2After.getActivePokemon());
        assertEquals(1, p2After.getDiscardPile().size());
        assertEquals("Charmander", p2After.getDiscardPile().get(0).getCardDefinition().getName());

        // Attacking player took 1 prize card (2 prize cards left - 1 taken = 1 prize card remaining)
        assertEquals(1, result.getUpdatedState().getPlayer1State().getPrizeCards().size());
    }

    @Test
    void testVictoryConditions() {
        // 1. Victory by Prize Cards depletion
        gameState.setStatus(GameStatus.ACTIVE);
        gameState.getPlayer1State().getPrizeCards().clear(); // P1 taken all prizes
        
        Optional<VictoryResult> prizesVictory = victoryConditionChecker.check(gameState);
        assertTrue(prizesVictory.isPresent());
        assertEquals(p1Id, prizesVictory.get().getWinnerId());
        assertEquals(VictoryType.PRIZES, prizesVictory.get().getVictoryType());

        // Reset prizes
        gameState.getPlayer1State().getPrizeCards().add(new CardInstance());

        // 2. Victory by Knockout & No Bench Pokemon
        gameState.getPlayer2State().setActivePokemon(null);
        gameState.getPlayer2State().getBench().clear(); // No Pokemon left in play
        
        Optional<VictoryResult> knockoutVictory = victoryConditionChecker.check(gameState);
        assertTrue(knockoutVictory.isPresent());
        assertEquals(p1Id, knockoutVictory.get().getWinnerId());
        assertEquals(VictoryType.KNOCKOUT_NO_BENCH, knockoutVictory.get().getVictoryType());

        // Reset active
        PokemonInPlay activeP2 = new PokemonInPlay();
        activeP2.setInPlayId(UUID.randomUUID());
        activeP2.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Charmander").build()));
        activeP2.setCurrentHp(60);
        gameState.getPlayer2State().setActivePokemon(activeP2);

        // 3. Victory by Deck Out (opponents turn to draw, but deck is empty)
        gameState.setActivePlayerId(p2Id);
        gameState.setTurnPhase(TurnPhase.DRAW);
        gameState.getPlayer2State().getDeck().clear(); // P2 has to draw but has no cards

        Optional<VictoryResult> deckOutVictory = victoryConditionChecker.check(gameState);
        assertTrue(deckOutVictory.isPresent());
        assertEquals(p1Id, deckOutVictory.get().getWinnerId());
        assertEquals(VictoryType.DECK_OUT, deckOutVictory.get().getVictoryType());

        // 4. Sudden Death (both players satisfy victory conditions simultaneously)
        gameState.getPlayer1State().getPrizeCards().clear();
        gameState.getPlayer2State().getPrizeCards().clear(); // both empty
        gameState.setStatus(GameStatus.ACTIVE);

        Optional<VictoryResult> suddenDeathVictory = victoryConditionChecker.check(gameState);
        assertTrue(suddenDeathVictory.isPresent());
        assertNull(suddenDeathVictory.get().getWinnerId());
        assertEquals(VictoryType.SUDDEN_DEATH, suddenDeathVictory.get().getVictoryType());
    }
}
