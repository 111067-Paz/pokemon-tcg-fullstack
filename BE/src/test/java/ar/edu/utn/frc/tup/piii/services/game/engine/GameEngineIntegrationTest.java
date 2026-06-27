package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.action.*;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.*;
import ar.edu.utn.frc.tup.piii.services.game.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.game.setup.MatchCoinFlipService;
import ar.edu.utn.frc.tup.piii.services.game.setup.GameSetupService;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Test de Integración para verificar el ciclo de juego completo (Turn Cycle Integration).
 */
class GameEngineIntegrationTest {

    private GameEngine gameEngine;
    private GameState gameState;
    private final Long p1Id = 1L;
    private final Long p2Id = 2L;

    private UUID pikachuHandId;
    private UUID energyHandId;

    @BeforeEach
    void setUp() {
        // 1. Instanciar dependencias reales
        CoinFlipper coinFlipper = () -> true;
        StatusEffectManager realStatusEffectManager = new StatusEffectManager(coinFlipper);
        KnockoutService realKnockoutService = new KnockoutService();
        VictoryConditionChecker realVictoryConditionChecker = new VictoryConditionChecker();
        MulliganService realMulliganService = new MulliganService();
        MatchCoinFlipService coinFlipService = mock(MatchCoinFlipService.class);
        TurnManager turnManager = new TurnManager(realStatusEffectManager, realKnockoutService, realVictoryConditionChecker);
        GameSetupService realGameSetupService = new GameSetupService(coinFlipService, realMulliganService, turnManager);

        CardEffectStrategyResolver strategyResolver = mock(CardEffectStrategyResolver.class);
        RuleValidator ruleValidator = new RuleValidator(turnManager, realMulliganService, strategyResolver);
        
        // 2. Armar cadena de responsabilidad de ataques real
        DamageCalculator damageCalculator = new DamageCalculator();
        EnergyValidationHandler evh = new EnergyValidationHandler();
        ConfusionCheckHandler cch = new ConfusionCheckHandler(realStatusEffectManager);
        SelectionHandler sh = new SelectionHandler(new ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipService());
        PreAttackHandler pah = new PreAttackHandler(coinFlipper);
        List<AttackEffectStrategy> preStrategies = List.of(
                new ChargeDashPreDamageModifier()
        );
        ModifierHandler mh = new ModifierHandler(preStrategies);
        DamageCalculationHandler dch = new DamageCalculationHandler(damageCalculator);
        List<AttackEffectStrategy> postStrategies = List.of(
                new WoodHammerAttackEffect(),
                new ChargeDashPostDamageEffect()
        );
        PostDamageHandler pdh = new PostDamageHandler(realStatusEffectManager, Collections.emptyList(), postStrategies);
        KnockoutCheckHandler kch = new KnockoutCheckHandler(realKnockoutService);
        VictoryCheckHandler vch = new VictoryCheckHandler(realVictoryConditionChecker);
        EndTurnHandler eth = new EndTurnHandler(turnManager);

        // Enlazar handlers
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
        VictoryConditionChecker victoryChecker = new VictoryConditionChecker();

        gameEngine = new GameEngine(ruleValidator, dispatcher, victoryChecker);

        // 4. Configurar estado del juego inicial
        PlayerState p1 = new PlayerState();
        p1.setUserId(p1Id);
        p1.setHand(new ArrayList<>());
        p1.setDeck(new ArrayDeque<>());
        p1.setBench(new ArrayList<>());
        p1.setPrizeCards(new ArrayList<>(List.of(new CardInstance(), new CardInstance())));

        // Pikachu activo para P1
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

        // Charmander activo para P2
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

        // Mazo de P1 (se necesitan al menos 2 cartas ya que P1 robará una en su turno)
        p1.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()));
        p1.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()));

        // Mazo de P2 (se necesita al menos 1 carta para evitar deck out)
        p2.getDeck().push(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build()));

        // Cartas en la mano de P1
        pikachuHandId = UUID.randomUUID();
        p1.getHand().add(new CardInstance(pikachuHandId, CardDTO.builder()
                .name("Pikachu Basic")
                .supertype(CardSupertype.POKEMON)
                .subtypes(List.of("Basic"))
                .hp(60)
                .build()));

        energyHandId = UUID.randomUUID();
        p1.getHand().add(new CardInstance(energyHandId, CardDTO.builder()
                .name("Lightning Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(EnergyType.COLORLESS)
                .build()));

        gameState = new GameState();
        gameState.setMatchId(42L);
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
    void executeFullTurnCycle() {
        // --- 1. PASO: ROBO DE CARTA ---
        GameResult resultDraw = gameEngine.processAction(gameState, p1Id, new DrawCard());
        
        // Assertions
        assertTrue(resultDraw.getEvents().stream().anyMatch(e -> e.getType().equals("DRAW_CARD")));
        assertTrue(resultDraw.getUpdatedState().getTurnFlags().isHasDrawn());
        assertEquals(TurnPhase.MAIN, resultDraw.getUpdatedState().getTurnPhase()); // Avanzó a MAIN
        assertEquals(3, resultDraw.getUpdatedState().getPlayer1State().getHand().size());

        // --- 2. PASO: JUGAR POKEMON BÁSICO A LA BANCA ---
        GameResult resultPlay = gameEngine.processAction(resultDraw.getUpdatedState(), p1Id, new PlayBasicPokemon(pikachuHandId.toString()));
        
        // Assertions
        assertTrue(resultPlay.getEvents().stream().anyMatch(e -> e.getType().equals("PLAY_BASIC_POKEMON")));
        assertEquals(1, resultPlay.getUpdatedState().getPlayer1State().getBench().size());
        assertEquals("Pikachu Basic", resultPlay.getUpdatedState().getPlayer1State().getBench().get(0).getBaseCard().getCardDefinition().getName());
        assertEquals(2, resultPlay.getUpdatedState().getPlayer1State().getHand().size()); // Se quitó de la mano

        // --- 3. PASO: ADJUNTAR ENERGÍA ---
        UUID activeId = resultPlay.getUpdatedState().getPlayer1State().getActivePokemon().getInPlayId();
        GameResult resultEnergy = gameEngine.processAction(resultPlay.getUpdatedState(), p1Id, new AttachEnergy(energyHandId.toString(), (long) activeId.hashCode()));
        
        // Assertions
        assertTrue(resultEnergy.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACH_ENERGY")));
        assertTrue(resultEnergy.getUpdatedState().getTurnFlags().isHasAttachedEnergy());
        assertEquals(1, resultEnergy.getUpdatedState().getPlayer1State().getActivePokemon().getAttachedEnergies().size());
        assertEquals(1, resultEnergy.getUpdatedState().getPlayer1State().getHand().size()); // Solo queda la robada en la mano

        // --- 4. PASO: DECLARAR ATAQUE (Cierra turno automáticamente) ---
        GameResult resultAttack = gameEngine.processAction(resultEnergy.getUpdatedState(), p1Id, new DeclareAttack(0));
        
        // Assertions
        assertTrue(resultAttack.getEvents().stream().anyMatch(e -> e.getType().equals("ATTACK_RESOLVED")));
        
        // El defensor Charmander debió recibir 20 de daño (2 contadores)
        assertEquals(2, resultAttack.getUpdatedState().getPlayer2State().getActivePokemon().getDamageCounters());
        
        // Fin de turno automático del paso 10 de la cadena de responsabilidad
        assertEquals(p2Id, resultAttack.getUpdatedState().getActivePlayerId()); // Le toca a P2
        assertEquals(3, resultAttack.getUpdatedState().getTurnNumber());       // Incrementó el número de turno
        assertFalse(resultAttack.getUpdatedState().getTurnFlags().isHasDrawn()); // Reseteó flags
        assertFalse(resultAttack.getUpdatedState().getTurnFlags().isHasAttachedEnergy());
        assertEquals(TurnPhase.DRAW, resultAttack.getUpdatedState().getTurnPhase()); // Transicionó automáticamente a DRAW
    }

    @Test
    void testQuilladinWoodHammerSelfDamageIntegration() {
        PokemonInPlay activeP1 = gameState.getPlayer1State().getActivePokemon();
        activeP1.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Quilladin")
                .hp(90)
                .attacks(List.of(new AttackDTO(1L, "Wood Hammer", 70, List.of(EnergyType.GRASS), "This Pokémon does 10 damage to itself.")))
                .build()));
        activeP1.setCurrentHp(90);
        activeP1.setDamageCounters(0);
        activeP1.setAttachedEnergies(new ArrayList<>(List.of(
                new CardInstance(UUID.randomUUID(), CardDTO.builder()
                        .supertype(CardSupertype.ENERGY)
                        .energyType(EnergyType.GRASS)
                        .build())
        )));

        PokemonInPlay activeP2 = gameState.getPlayer2State().getActivePokemon();
        activeP2.setBaseCard(new CardInstance(activeP2.getBaseCard().getInstanceId(), CardDTO.builder()
                .name("Charmander")
                .hp(150)
                .build()));
        activeP2.setCurrentHp(150);

        gameState.setTurnPhase(TurnPhase.ATTACK);

        GameResult result = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0));

        PokemonInPlay p1ActiveAfter = result.getUpdatedState().getPlayer1State().getActivePokemon();
        assertEquals(1, p1ActiveAfter.getDamageCounters());
        assertEquals(80, p1ActiveAfter.getCurrentHp());
    }

    @Test
    void testGogoatChargeDashWithBoostIntegration() {
        PokemonInPlay activeP1 = gameState.getPlayer1State().getActivePokemon();
        activeP1.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Gogoat")
                .hp(110)
                .attacks(List.of(new AttackDTO(1L, "Charge Dash", 70, List.of(EnergyType.GRASS), "You may do 20 more damage. If you do, this Pokémon does 20 damage to itself.")))
                .build()));
        activeP1.setCurrentHp(110);
        activeP1.setDamageCounters(0);
        activeP1.setAttachedEnergies(new ArrayList<>(List.of(
                new CardInstance(UUID.randomUUID(), CardDTO.builder()
                        .supertype(CardSupertype.ENERGY)
                        .energyType(EnergyType.GRASS)
                        .build())
        )));

        PokemonInPlay activeP2 = gameState.getPlayer2State().getActivePokemon();
        activeP2.setBaseCard(new CardInstance(activeP2.getBaseCard().getInstanceId(), CardDTO.builder()
                .name("Charmander")
                .hp(150)
                .build()));
        activeP2.setCurrentHp(150);

        gameState.setTurnPhase(TurnPhase.ATTACK);

        GameResult result = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0, null, null, true));

        assertEquals(9, result.getUpdatedState().getPlayer2State().getActivePokemon().getDamageCounters());

        PokemonInPlay p1ActiveAfter = result.getUpdatedState().getPlayer1State().getActivePokemon();
        assertEquals(2, p1ActiveAfter.getDamageCounters());
        assertEquals(90, p1ActiveAfter.getCurrentHp());
    }

    @Test
    void testGogoatChargeDashWithoutBoostIntegration() {
        PokemonInPlay activeP1 = gameState.getPlayer1State().getActivePokemon();
        activeP1.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Gogoat")
                .hp(110)
                .attacks(List.of(new AttackDTO(1L, "Charge Dash", 70, List.of(EnergyType.GRASS), "")))
                .build()));
        activeP1.setCurrentHp(110);
        activeP1.setDamageCounters(0);
        activeP1.setAttachedEnergies(new ArrayList<>(List.of(
                new CardInstance(UUID.randomUUID(), CardDTO.builder()
                        .supertype(CardSupertype.ENERGY)
                        .energyType(EnergyType.GRASS)
                        .build())
        )));

        PokemonInPlay activeP2 = gameState.getPlayer2State().getActivePokemon();
        activeP2.setBaseCard(new CardInstance(activeP2.getBaseCard().getInstanceId(), CardDTO.builder()
                .name("Charmander")
                .hp(150)
                .build()));
        activeP2.setCurrentHp(150);

        gameState.setTurnPhase(TurnPhase.ATTACK);

        GameResult result = gameEngine.processAction(gameState, p1Id, new DeclareAttack(0, null, null, false));

        assertEquals(7, result.getUpdatedState().getPlayer2State().getActivePokemon().getDamageCounters());

        PokemonInPlay p1ActiveAfter = result.getUpdatedState().getPlayer1State().getActivePokemon();
        assertEquals(0, p1ActiveAfter.getDamageCounters());
        assertEquals(110, p1ActiveAfter.getCurrentHp());
    }
}
