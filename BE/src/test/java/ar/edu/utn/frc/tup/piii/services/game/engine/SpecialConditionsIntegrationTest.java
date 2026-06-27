package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.action.*;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.*;
import ar.edu.utn.frc.tup.piii.services.game.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.game.setup.GameSetupService;
import ar.edu.utn.frc.tup.piii.services.game.setup.MatchCoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Test de integración end-to-end del flujo de condiciones especiales (RF: Dormido, Envenenado,
 * Quemado, Confundido, Paralizado), ejecutado a través del motor REAL (RuleValidator,
 * StatusEffectManager, TurnManager y la cadena de ataque real), no de forma aislada.
 * <p>
 * Cubre explícitamente lo que la rúbrica pide y que {@code StatusEffectManagerTest} (unitario)
 * no puede demostrar por sí solo: que el bloqueo de movimientos inválidos, el orden de
 * procesamiento entre turnos y la incompatibilidad entre condiciones se respetan cuando todas
 * las piezas del engine colaboran juntas a través de {@link GameEngine#processAction}.
 */
@Tag("integration")
@DisplayName("Flujo de condiciones especiales (integración end-to-end)")
class SpecialConditionsIntegrationTest {

    private GameEngine gameEngine;
    private GameState gameState;
    private ControllableCoinFlipper coinFlipper;
    private final Long p1Id = 1L;
    private final Long p2Id = 2L;

    /** Doble de test controlable: permite fijar el resultado de la moneda en cada fase del escenario. */
    private static final class ControllableCoinFlipper implements CoinFlipper {
        private boolean nextResult = true;

        void forceHeads() {
            this.nextResult = true;
        }

        void forceTails() {
            this.nextResult = false;
        }

        @Override
        public boolean flipCoin() {
            return nextResult;
        }
    }

    @BeforeEach
    void setUp() {
        // 1. Instanciar dependencias reales (mismo wiring que GameEngineIntegrationTest)
        coinFlipper = new ControllableCoinFlipper();
        StatusEffectManager realStatusEffectManager = new StatusEffectManager(coinFlipper);
        KnockoutService realKnockoutService = new KnockoutService();
        VictoryConditionChecker realVictoryConditionChecker = new VictoryConditionChecker();
        MulliganService realMulliganService = new MulliganService();
        MatchCoinFlipService matchCoinFlipService = mock(MatchCoinFlipService.class);
        TurnManager turnManager = new TurnManager(realStatusEffectManager, realKnockoutService, realVictoryConditionChecker);
        GameSetupService realGameSetupService = new GameSetupService(matchCoinFlipService, realMulliganService, turnManager);

        CardEffectStrategyResolver strategyResolver = mock(CardEffectStrategyResolver.class);
        RuleValidator ruleValidator = new RuleValidator(turnManager, realMulliganService, strategyResolver);

        // 2. Armar la cadena de responsabilidad de ataques real
        DamageCalculator damageCalculator = new DamageCalculator();
        EnergyValidationHandler evh = new EnergyValidationHandler();
        ConfusionCheckHandler cch = new ConfusionCheckHandler(realStatusEffectManager);
        SelectionHandler sh = new SelectionHandler(new CoinFlipService());
        PreAttackHandler pah = new PreAttackHandler(coinFlipper);
        ModifierHandler mh = new ModifierHandler(Collections.emptyList());
        DamageCalculationHandler dch = new DamageCalculationHandler(damageCalculator);
        PostDamageHandler pdh = new PostDamageHandler(realStatusEffectManager, Collections.emptyList(), Collections.emptyList());
        KnockoutCheckHandler kch = new KnockoutCheckHandler(realKnockoutService);
        VictoryCheckHandler vch = new VictoryCheckHandler(realVictoryConditionChecker);
        EndTurnHandler eth = new EndTurnHandler(turnManager);

        evh.setNextHandler(cch);
        cch.setNextHandler(sh);
        sh.setNextHandler(pah);
        pah.setNextHandler(mh);
        mh.setNextHandler(dch);
        dch.setNextHandler(pdh);
        pdh.setNextHandler(kch);
        kch.setNextHandler(vch);
        vch.setNextHandler(eth);

        AttackChainBuilder chainBuilder = mock(AttackChainBuilder.class);
        org.mockito.Mockito.when(chainBuilder.buildChain()).thenReturn(evh);

        // 3. Crear el dispatcher e integrar al motor
        GameActionDispatcher dispatcher = new GameActionDispatcher(strategyResolver, turnManager, chainBuilder, realGameSetupService, realMulliganService);
        gameEngine = new GameEngine(ruleValidator, dispatcher, realVictoryConditionChecker);

        // 4. Estado inicial: P1 activo con un ataque de 1 energía incolora, P2 activo de respaldo.
        PlayerState p1 = new PlayerState();
        p1.setUserId(p1Id);
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayDeque<>(List.of(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()))));
        p1.setBench(new ArrayList<>());
        p1.setPrizeCards(new ArrayList<>(List.of(new CardInstance(), new CardInstance())));

        PokemonInPlay activeP1 = new PokemonInPlay();
        activeP1.setInPlayId(UUID.randomUUID());
        activeP1.setConditions(new HashSet<>());
        activeP1.setActive(true);
        activeP1.setTurnEnteredPlay(1);
        activeP1.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Pikachu")
                .hp(60)
                .attacks(List.of(new AttackDTO(1L, "Thunder Shock", 20, List.of(EnergyType.COLORLESS), "")))
                .build()));
        activeP1.setCurrentHp(60);
        activeP1.setDamageCounters(0);
        activeP1.setAttachedEnergies(new ArrayList<>(List.of(
                new CardInstance(UUID.randomUUID(), CardDTO.builder().supertype(CardSupertype.ENERGY).energyType(EnergyType.COLORLESS).build())
        )));
        p1.setActivePokemon(activeP1);

        PlayerState p2 = new PlayerState();
        p2.setUserId(p2Id);
        p2.setHand(new ArrayList<>());
        p2.setDeck(new ArrayDeque<>(List.of(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()))));
        p2.setBench(new ArrayList<>());
        p2.setPrizeCards(new ArrayList<>(List.of(new CardInstance(), new CardInstance())));

        PokemonInPlay activeP2 = new PokemonInPlay();
        activeP2.setInPlayId(UUID.randomUUID());
        activeP2.setConditions(new HashSet<>());
        activeP2.setActive(true);
        activeP2.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Charmander").hp(150).build()));
        activeP2.setCurrentHp(150);
        activeP2.setDamageCounters(0);
        activeP2.setAttachedEnergies(new ArrayList<>());
        p2.setActivePokemon(activeP2);

        gameState = new GameState();
        gameState.setMatchId(99L);
        gameState.setPlayer1State(p1);
        gameState.setPlayer2State(p2);
        gameState.setActivePlayerId(p1Id);
        gameState.setStatus(GameStatus.ACTIVE);
        gameState.setTurnPhase(TurnPhase.MAIN);
        gameState.setTurnNumber(3);
        gameState.setFirstTurnOfGame(false);
        gameState.setTurnFlags(new TurnFlags());
    }

    @Test
    @DisplayName("Pokemon Paralizado: no puede atacar y la condición se limpia recién al terminar SU turno")
    void paralyzedActivePokemon_blocksAttack_andClearsAtEndOfThatPlayersTurn() {
        // GIVEN: el activo de P1 esta Paralizado (simula que se le aplico en un turno anterior)
        PokemonInPlay p1Active = gameState.getPlayer1State().getActivePokemon();
        p1Active.getConditions().add(SpecialCondition.PARALYZED);
        int p2DamageBefore = gameState.getPlayer2State().getActivePokemon().getDamageCounters();

        // WHEN: P1 intenta atacar estando paralizado
        GameResult attackResult = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0));

        // THEN: el motor rechaza la acción (RuleValidator + GameEngine), el estado no se muta
        assertTrue(attackResult.getEvents().stream().anyMatch(e -> e.getType().equals("INVALID_ACTION")));
        assertFalse(attackResult.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACK_RESOLVED")));
        assertEquals(p2DamageBefore, gameState.getPlayer2State().getActivePokemon().getDamageCounters());
        assertTrue(p1Active.getConditions().contains(SpecialCondition.PARALYZED));
        assertEquals(p1Id, attackResult.getUpdatedState().getActivePlayerId());

        // WHEN: P1 no puede hacer nada más este turno y lo termina explícitamente
        GameResult endTurnResult = gameEngine.processAction(attackResult.getUpdatedState(), p1Id, new EndTurn());

        // THEN: el turno pasa a P2 y la condición de P1 (el jugador cuyo turno terminó) se limpia
        assertEquals(p2Id, endTurnResult.getUpdatedState().getActivePlayerId());
        assertEquals(4, endTurnResult.getUpdatedState().getTurnNumber());
        assertFalse(p1Active.getConditions().contains(SpecialCondition.PARALYZED));
    }

    @Test
    @DisplayName("Pokemon Confundido + ceca (TAILS): el ataque falla y se autoinflige 3 contadores de daño")
    void confusedActivePokemon_onTailsFlip_attackFailsAndSelfDamages3Counters() {
        // GIVEN: el activo de P1 esta Confundido y la moneda va a salir CECA (TAILS)
        PokemonInPlay p1Active = gameState.getPlayer1State().getActivePokemon();
        p1Active.getConditions().add(SpecialCondition.CONFUSED);
        coinFlipper.forceTails();
        int p2DamageBefore = gameState.getPlayer2State().getActivePokemon().getDamageCounters();

        // WHEN
        GameResult result = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0));

        // THEN: la cadena se detiene en ConfusionCheckHandler; nunca llega a DamageCalculationHandler
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("COIN_FLIP") && e.getMessage().contains("TAILS")));
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACK_FAILED")));
        assertFalse(result.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACK_RESOLVED")));
        assertEquals(3, p1Active.getDamageCounters());
        assertEquals(p2DamageBefore, gameState.getPlayer2State().getActivePokemon().getDamageCounters());
        assertTrue(p1Active.getConditions().contains(SpecialCondition.CONFUSED));

        // THEN: el dispatcher termina el turno explícitamente (GameActionDispatcher línea ~304),
        // ya que la cadena nunca llega a EndTurnHandler cuando el ataque falla por confusión.
        assertEquals(p2Id, result.getUpdatedState().getActivePlayerId());
        assertEquals(4, result.getUpdatedState().getTurnNumber());
    }

    @Test
    @DisplayName("Pokemon Confundido + cara (HEADS): el ataque procede normalmente, sin autodaño")
    void confusedActivePokemon_onHeadsFlip_attackProceedsAndDealsDamageNormally() {
        // GIVEN: el activo de P1 esta Confundido pero la moneda va a salir CARA (HEADS)
        PokemonInPlay p1Active = gameState.getPlayer1State().getActivePokemon();
        p1Active.getConditions().add(SpecialCondition.CONFUSED);
        coinFlipper.forceHeads();

        // WHEN
        GameResult result = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0));

        // THEN: el ataque se resuelve y llega hasta el defensor; el atacante no se autodaña
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACK_RESOLVED")));
        assertEquals(2, result.getUpdatedState().getPlayer2State().getActivePokemon().getDamageCounters()); // 20 dmg -> 2 contadores
        assertEquals(0, p1Active.getDamageCounters());

        // THEN: el ataque exitoso también dispara el fin de turno automático (EndTurnHandler, último de la cadena)
        assertEquals(p2Id, result.getUpdatedState().getActivePlayerId());
        assertEquals(4, result.getUpdatedState().getTurnNumber());
    }

    @Test
    @DisplayName("Incompatibilidad: un ataque que inflige Paralizado reemplaza el Confundido previo del defensor")
    void incompatibleConditions_attackInflictingParalyzed_overridesExistingConfusedOnDefender() {
        // GIVEN: el defensor (P2) ya esta Confundido por un efecto anterior; P1 ataca con un
        // efecto que inflige Paralizado (sin "flip a coin", aplica directo).
        PokemonInPlay p2Active = gameState.getPlayer2State().getActivePokemon();
        p2Active.getConditions().add(SpecialCondition.CONFUSED);

        PokemonInPlay p1Active = gameState.getPlayer1State().getActivePokemon();
        p1Active.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Pikachu")
                .hp(60)
                .attacks(List.of(new AttackDTO(1L, "Static Shock", 20, List.of(EnergyType.COLORLESS),
                        "Your opponent's Active Pokemon is now Paralyzed.")))
                .build()));

        // WHEN
        GameResult result = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0));

        // THEN: el ataque se resuelve y la condición resultante es Paralizado, no ambas a la vez
        assertTrue(result.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACK_RESOLVED")));
        assertTrue(p2Active.getConditions().contains(SpecialCondition.PARALYZED));
        assertFalse(p2Active.getConditions().contains(SpecialCondition.CONFUSED));
    }
}
