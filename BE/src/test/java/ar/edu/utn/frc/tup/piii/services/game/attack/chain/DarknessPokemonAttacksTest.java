package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.UpsideDownEvolutionStrategy;
import ar.edu.utn.frc.tup.piii.services.game.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class DarknessPokemonAttacksTest {

    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private CoinFlipper coinFlipper;
    private StatusEffectManager statusEffectManager;

    @BeforeEach
    void setUp() {
        gameState = new GameState();
        player1 = new PlayerState();
        player1.setUserId(1L);
        player1.setHand(new ArrayList<>());
        player1.setDeck(new ArrayDeque<>());
        player1.setDiscardPile(new ArrayList<>());
        player1.setBench(new ArrayList<>());

        player2 = new PlayerState();
        player2.setUserId(2L);
        player2.setHand(new ArrayList<>());
        player2.setDeck(new ArrayDeque<>());
        player2.setDiscardPile(new ArrayList<>());
        player2.setBench(new ArrayList<>());

        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setActivePlayerId(1L);

        attacker = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Sableye").hp(80).pokemonType(EnergyType.DARKNESS).build()), 80, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        defender = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Sandile").hp(70).pokemonType(EnergyType.DARKNESS).build()), 70, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);

        coinFlipper = Mockito.mock(CoinFlipper.class);
        statusEffectManager = new StatusEffectManager(coinFlipper);
    }

    @Test
    void testFilchAttackEffect() {
        FilchAttackEffect strategy = new FilchAttackEffect();
        assertTrue(strategy.supports("Filch"));
        assertFalse(strategy.isPreDamage());

        CardInstance card = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Zorua").build());
        player1.getDeck().add(card);

        AttackContext context = new AttackContext(gameState, 1L, "Filch", 0);
        strategy.execute(context);

        assertTrue(player1.getHand().contains(card));
        assertTrue(player1.getDeck().isEmpty());
    }

    @Test
    void testRipClawAttackEffect() {
        RipClawAttackEffect strategy = new RipClawAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Rip Claw"));

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Darkness Energy").energyType(EnergyType.DARKNESS).supertype(CardSupertype.ENERGY).build());
        defender.getAttachedEnergies().add(energy);

        // Heads -> discards energy
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Rip Claw", 30);
        strategy.execute(context);

        assertTrue(defender.getAttachedEnergies().isEmpty());
        assertTrue(player2.getDiscardPile().contains(energy));
    }

    @Test
    void testCrunchAttackEffect() {
        CrunchAttackEffect strategy = new CrunchAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Crunch"));

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Darkness Energy").energyType(EnergyType.DARKNESS).supertype(CardSupertype.ENERGY).build());
        defender.getAttachedEnergies().add(energy);

        // Tails -> no discard
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext context = new AttackContext(gameState, 1L, "Crunch", 20);
        strategy.execute(context);

        assertEquals(1, defender.getAttachedEnergies().size());
        assertTrue(player2.getDiscardPile().isEmpty());
    }

    @Test
    void testBotherAttackEffect() {
        BotherAttackEffect strategy = new BotherAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Bother"));

        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Bother", 50);
        strategy.execute(context);

        assertTrue(player2.isSupporterBlocked());
    }

    @Test
    void testKnockBackAttackEffect() {
        KnockBackAttackEffect strategy = new KnockBackAttackEffect();
        assertTrue(strategy.supports("Knock Back"));

        PokemonInPlay bench1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Krokorok").build()), 90, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player2.getBench().add(bench1);

        AttackContext context = new AttackContext(gameState, 1L, "Knock Back", 80);
        strategy.execute(context);

        assertSame(bench1, player2.getActivePokemon());
        assertTrue(player2.getBench().contains(defender));
    }

    @Test
    void testNastyPlotAttackEffect() {
        NastyPlotAttackEffect strategy = new NastyPlotAttackEffect();
        assertTrue(strategy.supports("Nasty Plot"));

        CardInstance card = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Zoroark").build());
        player1.getDeck().add(card);

        AttackContext context = new AttackContext(gameState, 1L, "Nasty Plot", 0);
        strategy.execute(context);

        assertTrue(player1.getHand().contains(card));
        assertTrue(player1.getDeck().isEmpty());
    }

    @Test
    void testCornerAttackEffect() {
        CornerAttackEffect strategy = new CornerAttackEffect();
        assertTrue(strategy.supports("Corner"));

        AttackContext context = new AttackContext(gameState, 1L, "Corner", 30);
        strategy.execute(context);

        assertTrue(defender.isRetreatBlocked());
    }

    @Test
    void testNightClawAttackEffect() {
        NightClawAttackEffect strategy = new NightClawAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Night Claw"));

        CardInstance e1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Darkness Energy").energyType(EnergyType.DARKNESS).supertype(CardSupertype.ENERGY).build());
        CardInstance e2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Colorless Energy").energyType(EnergyType.COLORLESS).supertype(CardSupertype.ENERGY).build());
        attacker.getAttachedEnergies().add(e1);
        attacker.getAttachedEnergies().add(e2);

        // Tails -> discards 2 energies
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext context = new AttackContext(gameState, 1L, "Night Claw", 100);
        strategy.execute(context);

        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertEquals(2, player1.getDiscardPile().size());
    }

    @Test
    void testConfusionWaveAttackEffect() {
        ConfusionWaveAttackEffect strategy = new ConfusionWaveAttackEffect(statusEffectManager);
        assertTrue(strategy.supports("Confusion Wave"));

        AttackContext context = new AttackContext(gameState, 1L, "Confusion Wave", 0);
        strategy.execute(context);

        assertTrue(attacker.getConditions().contains(SpecialCondition.CONFUSED));
        assertTrue(defender.getConditions().contains(SpecialCondition.CONFUSED));
    }

    @Test
    void testMentalTrashAttackEffect() {
        MentalTrashAttackEffect strategy = new MentalTrashAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Mental Trash"));

        CardInstance h1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").build());
        CardInstance h2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Malamar").build());
        player2.getHand().add(h1);
        player2.getHand().add(h2);

        // 2 tails, 2 heads -> discards 2 cards
        when(coinFlipper.flipCoin()).thenReturn(false, false, true, true);
        AttackContext context = new AttackContext(gameState, 1L, "Mental Trash", 0);
        strategy.execute(context);

        assertTrue(player2.getHand().isEmpty());
        assertEquals(2, player2.getDiscardPile().size());
    }

    @Test
    void testDistortionBeamAttackEffect() {
        DistortionBeamAttackEffect strategy = new DistortionBeamAttackEffect(coinFlipper, statusEffectManager);
        assertTrue(strategy.supports("Distortion Beam"));

        // Heads -> sleep
        when(coinFlipper.flipCoin()).thenReturn(true);
        AttackContext context = new AttackContext(gameState, 1L, "Distortion Beam", 30);
        strategy.execute(context);
        assertTrue(defender.getConditions().contains(SpecialCondition.ASLEEP));

        // Tails -> confused
        defender.getConditions().clear();
        when(coinFlipper.flipCoin()).thenReturn(false);
        context = new AttackContext(gameState, 1L, "Distortion Beam", 30);
        strategy.execute(context);
        assertTrue(defender.getConditions().contains(SpecialCondition.CONFUSED));
    }

    @Test
    void testMentalPanicAttackEffectAndHandler() {
        MentalPanicAttackEffect strategy = new MentalPanicAttackEffect();
        assertTrue(strategy.supports("Mental Panic"));

        AttackContext context = new AttackContext(gameState, 1L, "Mental Panic", 30);
        strategy.execute(context);
        assertTrue(defender.isMentalPanicActive());

        // Now defender (under mental panic) attacks. Player 2 active.
        gameState.setActivePlayerId(2L);
        PreAttackHandler handler = new PreAttackHandler(coinFlipper);

        // Tails -> attack fails
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext attackContext = new AttackContext(gameState, 2L, "Ram", 20);
        handler.process(attackContext);
        assertTrue(attackContext.isAttackFailed());
        assertTrue(attackContext.isTurnEnded());

        // Heads -> attack succeeds
        when(coinFlipper.flipCoin()).thenReturn(true);
        attackContext = new AttackContext(gameState, 2L, "Ram", 20);
        handler.process(attackContext);
        assertFalse(attackContext.isAttackFailed());
        assertFalse(attackContext.isTurnEnded());
    }

    @Test
    void testOblivionWingAttackEffect() {
        OblivionWingAttackEffect strategy = new OblivionWingAttackEffect();
        assertTrue(strategy.supports("Oblivion Wing"));

        CardInstance darkEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Darkness Energy").energyType(EnergyType.DARKNESS).supertype(CardSupertype.ENERGY).build());
        player1.getDiscardPile().add(darkEnergy);

        PokemonInPlay bench1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(bench1);

        AttackContext context = new AttackContext(gameState, 1L, "Oblivion Wing", 30);
        strategy.execute(context);

        assertTrue(player1.getDiscardPile().isEmpty());
        assertEquals(1, bench1.getAttachedEnergies().size());
        assertEquals(darkEnergy, bench1.getAttachedEnergies().get(0));
    }

    @Test
    void testDarknessBladeAttackEffectAndHandler() {
        DarknessBladeAttackEffect strategy = new DarknessBladeAttackEffect(coinFlipper);
        assertTrue(strategy.supports("Darkness Blade"));

        // Tails -> sets attackBlocked
        when(coinFlipper.flipCoin()).thenReturn(false);
        AttackContext context = new AttackContext(gameState, 1L, "Darkness Blade", 100);
        strategy.execute(context);
        assertTrue(attacker.isAttackBlocked());

        // Attack is blocked
        PreAttackHandler handler = new PreAttackHandler(coinFlipper);
        AttackContext attackContext = new AttackContext(gameState, 1L, "Darkness Blade", 100);
        handler.process(attackContext);
        assertTrue(attackContext.isAttackFailed());
        assertTrue(attackContext.isTurnEnded());
    }

    @Test
    void testEvilBallAttackEffect() {
        EvilBallAttackEffect strategy = new EvilBallAttackEffect();
        assertTrue(strategy.supports("Evil Ball"));
        assertTrue(strategy.isPreDamage());

        CardInstance e1 = new CardInstance(UUID.randomUUID(), CardDTO.builder().build());
        attacker.getAttachedEnergies().add(e1);

        CardInstance e2 = new CardInstance(UUID.randomUUID(), CardDTO.builder().build());
        CardInstance e3 = new CardInstance(UUID.randomUUID(), CardDTO.builder().build());
        defender.getAttachedEnergies().add(e2);
        defender.getAttachedEnergies().add(e3);

        AttackContext context = new AttackContext(gameState, 1L, "Evil Ball", 20);
        strategy.execute(context);

        // 3 total energies -> 3 * 20 = 60 extra damage -> 20 + 60 = 80 base damage
        assertEquals(80, context.getBaseDamage());
    }

    @Test
    void testYCycloneAttackEffect() {
        YCycloneAttackEffect strategy = new YCycloneAttackEffect();
        assertTrue(strategy.supports("Y Cyclone"));

        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Darkness Energy").build());
        attacker.getAttachedEnergies().add(energy);

        PokemonInPlay bench1 = new PokemonInPlay(UUID.randomUUID(), new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Inkay").build()), 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);
        player1.getBench().add(bench1);

        AttackContext context = new AttackContext(gameState, 1L, "Y Cyclone", 90);
        strategy.execute(context);

        assertTrue(attacker.getAttachedEnergies().isEmpty());
        assertEquals(1, bench1.getAttachedEnergies().size());
        assertEquals(energy, bench1.getAttachedEnergies().get(0));
    }

    @Test
    void testPunctureBypassesResistance() {
        DamageCalculator calculator = new DamageCalculator();

        attacker.getBaseCard().getCardDefinition().setPokemonType(EnergyType.DARKNESS);
        defender.setResistance("DARKNESS");
        defender.setResistanceValue(-20);

        // Standard attack without bypass -> resistance reduces damage by 20 (50 -> 30)
        AttackContext contextStandard = new AttackContext(gameState, 1L, "Darkness Fang", 50);
        calculator.calculate(contextStandard);
        assertEquals(30, contextStandard.getCalculatedDamage());

        // Puncture attack -> bypasses resistance, damage remains 50
        AttackContext contextPuncture = new AttackContext(gameState, 1L, "Puncture", 50);
        calculator.calculate(contextPuncture);
        assertEquals(50, contextPuncture.getCalculatedDamage());
    }

    @Test
    void testUpsideDownEvolutionStrategy() {
        UpsideDownEvolutionStrategy strategy = new UpsideDownEvolutionStrategy();

        CardDTO inkayDef = CardDTO.builder()
                .name("Inkay")
                .abilities(List.of(AbilityDTO.builder().id(1L).name("Upside-Down Evolution").abilityType("Ability").effectText("").build()))
                .build();
        assertTrue(strategy.supports(inkayDef));

        CardInstance inkayInstance = new CardInstance(UUID.randomUUID(), inkayDef);
        PokemonInPlay inkayInPlay = new PokemonInPlay(UUID.randomUUID(), inkayInstance, 60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        player1.setActivePokemon(inkayInPlay);

        // Set confused
        inkayInPlay.getConditions().add(SpecialCondition.CONFUSED);

        CardInstance malamarInDeck = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Malamar")
                .supertype(CardSupertype.POKEMON)
                .evolvesFrom("Inkay")
                .hp(100)
                .build());
        player1.getDeck().add(malamarInDeck);

        // Validate
        ValidationResult valResult = strategy.validate(gameState, 1L, inkayDef, inkayInPlay.getInPlayId(), inkayInPlay.getInPlayId());
        assertTrue(valResult.valid());

        // Execute
        strategy.execute(gameState, 1L, inkayDef, inkayInPlay.getInPlayId(), inkayInPlay.getInPlayId());

        assertEquals("Malamar", inkayInPlay.getBaseCard().getCardDefinition().getName());
        assertFalse(inkayInPlay.getConditions().contains(SpecialCondition.CONFUSED)); // Cleared
        assertEquals(1, inkayInPlay.getPreEvolutions().size());
        assertEquals("Inkay", inkayInPlay.getPreEvolutions().get(0).getCardDefinition().getName());
        assertTrue(player1.getDeck().isEmpty());
    }
}
