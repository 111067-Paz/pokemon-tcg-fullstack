package ar.edu.utn.frc.tup.piii.services.game.rule;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.action.*;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnPhaseState;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategy;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.FairyTransferStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RuleValidatorTest {

    @Mock
    private TurnManager turnManager;

    @Mock
    private TurnPhaseState turnPhaseState;

    @Mock
    private MulliganService mulliganService;

    @Mock
    private CardEffectStrategyResolver cardEffectStrategyResolver;

    @Mock
    private CardEffectStrategy cardEffectStrategy;

    @InjectMocks
    private RuleValidator ruleValidator;

    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;
    private TurnFlags turnFlags;
    private final Long p1Id = 1L;
    private final Long p2Id = 2L;

    @BeforeEach
    void setUp() {
        player1 = new PlayerState();
        player1.setUserId(p1Id);
        player1.setHand(new ArrayList<>());
        player1.setDeck(new ArrayDeque<>());
        player1.setDiscardPile(new ArrayList<>());
        player1.setPrizeCards(new ArrayList<>());
        player1.setBench(new ArrayList<>());

        player2 = new PlayerState();
        player2.setUserId(p2Id);
        player2.setHand(new ArrayList<>());
        player2.setDeck(new ArrayDeque<>());
        player2.setDiscardPile(new ArrayList<>());
        player2.setPrizeCards(new ArrayList<>());
        player2.setBench(new ArrayList<>());

        turnFlags = new TurnFlags();

        gameState = new GameState();
        gameState.setMatchId(100L);
        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setActivePlayerId(p1Id);
        gameState.setTurnFlags(turnFlags);
        gameState.setTurnPhase(TurnPhase.MAIN);
        gameState.setFirstTurnOfGame(false);
        gameState.setTurnNumber(2);

        // Default lenient stubbing for trainer strategies to keep other tests passing
        lenient().when(cardEffectStrategyResolver.hasStrategyFor(any(CardDTO.class))).thenReturn(true);
    }

    @Test
    void validateAction_NotYourTurn() {
        gameState.setActivePlayerId(p2Id); // P2's turn, but P1 attempts action
        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DrawCard());
        assertFalse(result.valid());
        assertEquals(RuleViolation.NOT_YOUR_TURN, result.errorCode());
    }

    @Test
    void validateAction_WrongPhase() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canDraw()).thenReturn(false);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DrawCard());
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateDrawCard_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canDraw()).thenReturn(true);

        CardDTO cardDef = CardDTO.builder().name("Energy").supertype(CardSupertype.ENERGY).build();
        player1.getDeck().push(new CardInstance(UUID.randomUUID(), cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DrawCard());
        assertTrue(result.valid());
    }

    @Test
    void validateDrawCard_DeckEmpty() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canDraw()).thenReturn(true);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DrawCard());
        assertFalse(result.valid());
        assertEquals(RuleViolation.DECK_EMPTY, result.errorCode());
    }

    @Test
    void validateDrawCard_AlreadyDrawn() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canDraw()).thenReturn(true);

        CardDTO cardDef = CardDTO.builder().name("Energy").supertype(CardSupertype.ENERGY).build();
        player1.getDeck().push(new CardInstance(UUID.randomUUID(), cardDef));
        turnFlags.setHasDrawn(true); // Already drawn

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DrawCard());
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validatePlayBasicPokemon_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayBasicPokemon()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Pikachu")
                .supertype(CardSupertype.POKEMON)
                .subtypes(List.of("Basic"))
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayBasicPokemon(cardId.toString()));
        assertTrue(result.valid());
    }

    @Test
    void validatePlayBasicPokemon_NotInHand() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayBasicPokemon()).thenReturn(true);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayBasicPokemon(UUID.randomUUID().toString()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validatePlayBasicPokemon_NotAPokemon() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayBasicPokemon()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Potion")
                .supertype(CardSupertype.TRAINER)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayBasicPokemon(cardId.toString()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validatePlayBasicPokemon_NotBasic() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayBasicPokemon()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .subtypes(List.of("Stage 1"))
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayBasicPokemon(cardId.toString()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validatePlayBasicPokemon_BenchFull() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayBasicPokemon()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Pikachu")
                .supertype(CardSupertype.POKEMON)
                .subtypes(List.of("Basic"))
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        for (int i = 0; i < 5; i++) {
            player1.getBench().add(new PokemonInPlay());
        }

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayBasicPokemon(cardId.toString()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.BENCH_FULL, result.errorCode());
    }

    @Test
    void validateAttachEnergy_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttachEnergy()).thenReturn(true);

        UUID energyId = UUID.randomUUID();
        CardDTO energyDef = CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build();
        player1.getHand().add(new CardInstance(energyId, energyDef));

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Active").build()));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new AttachEnergy(energyId.toString(), (long) activeId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateAttachEnergy_AlreadyAttached() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttachEnergy()).thenReturn(true);
        turnFlags.setHasAttachedEnergy(true); // Flag set

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new AttachEnergy(UUID.randomUUID().toString(), 0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.ALREADY_ATTACHED_ENERGY, result.errorCode());
    }

    @Test
    void validateAttachEnergy_NotInHand() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttachEnergy()).thenReturn(true);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new AttachEnergy(UUID.randomUUID().toString(), 0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateAttachEnergy_NotEnergyCard() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttachEnergy()).thenReturn(true);

        UUID energyId = UUID.randomUUID();
        CardDTO energyDef = CardDTO.builder().name("Pikachu").supertype(CardSupertype.POKEMON).build();
        player1.getHand().add(new CardInstance(energyId, energyDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new AttachEnergy(energyId.toString(), 0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateAttachEnergy_TargetNotInPlay() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttachEnergy()).thenReturn(true);

        UUID energyId = UUID.randomUUID();
        CardDTO energyDef = CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build();
        player1.getHand().add(new CardInstance(energyId, energyDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new AttachEnergy(energyId.toString(), 0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateUseAbility_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(cardEffectStrategy);
        when(cardEffectStrategy.validate(any(), any(), any(), any(), any())).thenReturn(ValidationResult.ok());

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new UseAbility((long) activeId.hashCode(), 0));
        assertTrue(result.valid());
    }

    @Test
    void validateUseAbility_AlreadyUsedThisTurn() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);
        turnFlags.setHasUsedAbility(true);

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(cardEffectStrategy);
        when(cardEffectStrategy.isTurnLimitBypassed()).thenReturn(false);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new UseAbility((long) activeId.hashCode(), 0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.ALREADY_USED_ABILITY, result.errorCode());
    }

    @Test
    void validateUseAbility_PokemonNotInPlay() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new UseAbility(999L, 0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateUseAbility_FairyTransfer_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);
        turnFlags.setHasUsedAbility(true); // Should be bypassed

        UUID aromatisseId = UUID.randomUUID();
        PokemonInPlay aromatissePip = new PokemonInPlay();
        aromatissePip.setInPlayId(aromatisseId);
        AbilityDTO ability = AbilityDTO.builder().name("Fairy Transfer").build();
        CardDTO cardDef = CardDTO.builder().name("Aromatisse").abilities(List.of(ability)).build();
        aromatissePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(aromatissePip);

        UUID sourceId = UUID.randomUUID();
        PokemonInPlay sourcePip = new PokemonInPlay();
        sourcePip.setInPlayId(sourceId);
        CardDTO fairyEnergy = CardDTO.builder().supertype(CardSupertype.ENERGY).energyType(EnergyType.FAIRY).build();
        sourcePip.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), fairyEnergy));
        player1.getBench().add(sourcePip);

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        player1.getBench().add(targetPip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(new FairyTransferStrategy());

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new UseAbility((long) aromatisseId.hashCode(), 0, (long) sourceId.hashCode(), (long) targetId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateUseAbility_FairyTransfer_NoFairyEnergy() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID aromatisseId = UUID.randomUUID();
        PokemonInPlay aromatissePip = new PokemonInPlay();
        aromatissePip.setInPlayId(aromatisseId);
        AbilityDTO ability = AbilityDTO.builder().name("Fairy Transfer").build();
        CardDTO cardDef = CardDTO.builder().name("Aromatisse").abilities(List.of(ability)).build();
        aromatissePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(aromatissePip);

        UUID sourceId = UUID.randomUUID();
        PokemonInPlay sourcePip = new PokemonInPlay();
        sourcePip.setInPlayId(sourceId);
        // Attachment is NOT Fairy Energy
        CardDTO waterEnergy = CardDTO.builder().supertype(CardSupertype.ENERGY).energyType(EnergyType.WATER).build();
        sourcePip.getAttachedEnergies().add(new CardInstance(UUID.randomUUID(), waterEnergy));
        player1.getBench().add(sourcePip);

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        player1.getBench().add(targetPip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(new FairyTransferStrategy());

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new UseAbility((long) aromatisseId.hashCode(), 0, (long) sourceId.hashCode(), (long) targetId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.INSUFFICIENT_ENERGY, result.errorCode());
    }

    @Test
    void validateUseAbility_FairyTransfer_MissingTargets() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID aromatisseId = UUID.randomUUID();
        PokemonInPlay aromatissePip = new PokemonInPlay();
        aromatissePip.setInPlayId(aromatisseId);
        AbilityDTO ability = AbilityDTO.builder().name("Fairy Transfer").build();
        CardDTO cardDef = CardDTO.builder().name("Aromatisse").abilities(List.of(ability)).build();
        aromatissePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(aromatissePip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(new FairyTransferStrategy());

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new UseAbility((long) aromatisseId.hashCode(), 0, null, null));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validatePlayTrainer_ItemSuccess() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Potion")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.ITEM)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayItem(cardId.toString(), null));
        assertTrue(result.valid());
    }

    @Test
    void validatePlayTrainer_Item_BlockedByOpponentForestsCurse() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO itemDef = CardDTO.builder()
                .name("Potion")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.ITEM)
                .build();
        player1.getHand().add(new CardInstance(cardId, itemDef));

        AbilityDTO forestsCurse = AbilityDTO.builder().name("Forest's Curse").build();
        CardDTO trevenantDef = CardDTO.builder().name("Trevenant").abilities(List.of(forestsCurse)).build();
        PokemonInPlay opponentActive = new PokemonInPlay();
        opponentActive.setInPlayId(UUID.randomUUID());
        opponentActive.setBaseCard(new CardInstance(UUID.randomUUID(), trevenantDef));
        player2.setActivePokemon(opponentActive);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayItem(cardId.toString(), null));

        assertFalse(result.valid());
        assertEquals(RuleViolation.BLOCKED_BY_ABILITY, result.errorCode());
    }

    @Test
    void validatePlayTrainer_Item_AllowedWhenOpponentActiveHasNoForestsCurse() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO itemDef = CardDTO.builder()
                .name("Potion")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.ITEM)
                .build();
        player1.getHand().add(new CardInstance(cardId, itemDef));

        CardDTO pikachuDef = CardDTO.builder().name("Pikachu").build();
        PokemonInPlay opponentActive = new PokemonInPlay();
        opponentActive.setInPlayId(UUID.randomUUID());
        opponentActive.setBaseCard(new CardInstance(UUID.randomUUID(), pikachuDef));
        player2.setActivePokemon(opponentActive);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayItem(cardId.toString(), null));

        assertTrue(result.valid());
    }

    @Test
    void validatePlayTrainer_Item_NoStrategyFound() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO itemDef = CardDTO.builder()
                .name("Unknown Trainer Card")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.ITEM)
                .build();
        player1.getHand().add(new CardInstance(cardId, itemDef));

        // Stub the resolver to return false for this specific card
        when(cardEffectStrategyResolver.hasStrategyFor(itemDef)).thenReturn(false);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayItem(cardId.toString(), null));

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
        assertTrue(result.message().contains("No card effect strategy found"));
    }

    @Test
    void validatePlayTrainer_SupporterLimitReached() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);
        turnFlags.setHasPlayedSupporter(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Shauna")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.SUPPORTER)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlaySupporter(cardId.toString()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.ALREADY_PLAYED_SUPPORTER, result.errorCode());
    }

    @Test
    void validateRetreat_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(1).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        
        UUID energyId = UUID.randomUUID();
        CardInstance energyInstance = new CardInstance(energyId, CardDTO.builder().name("Water Energy").supertype(CardSupertype.ENERGY).build());
        activePip.setAttachedEnergies(new ArrayList<>(List.of(energyInstance)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat(0L));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_Asleep() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(0).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.ASLEEP))); // ASLEEP
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat(0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateRetreat_ActivePokemonNull_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        player1.setActivePokemon(null);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat(0L));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_FairyGardenDiscount_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO stadiumDef = CardDTO.builder().name("Fairy Garden").build();
        gameState.setStadiumCard(new CardInstance(UUID.randomUUID(), stadiumDef));

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(3).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance fairyEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Fairy Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(ar.edu.utn.frc.tup.piii.enums.EnergyType.FAIRY)
                .build());
        activePip.setAttachedEnergies(new ArrayList<>(List.of(fairyEnergy)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat(0L));
        assertTrue(result.valid());
    }

    @Test
    void validateDeclareAttack_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Thunder Shock", 30, List.of(EnergyType.COLORLESS), "");
        CardDTO activeDef = CardDTO.builder()
                .name("Pikachu")
                .attacks(List.of(attack))
                .build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Energy").energyType(EnergyType.FIRE).build());
        activePip.setAttachedEnergies(List.of(energyInstance));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertTrue(result.valid());
    }

    @Test
    void validateDeclareAttack_InsufficientEnergy() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Thunder", 100, List.of(EnergyType.LIGHTNING, EnergyType.LIGHTNING), "");
        CardDTO activeDef = CardDTO.builder()
                .name("Pikachu")
                .attacks(List.of(attack))
                .build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Energy").energyType(EnergyType.LIGHTNING).build());
        activePip.setAttachedEnergies(List.of(energyInstance)); // Only 1 lightning energy, requires 2
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.INSUFFICIENT_ENERGY, result.errorCode());
    }

    @Test
    void validateDeclareAttack_KingsShieldBlocked() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "King's Shield", 50, List.of(EnergyType.COLORLESS), "");
        CardDTO activeDef = CardDTO.builder()
                .name("Aegislash")
                .attacks(List.of(attack))
                .build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        activePip.setKingsShieldDisabledTurnsLeft(1); // Block active

        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Energy").energyType(EnergyType.FIRE).build());
        activePip.setAttachedEnergies(List.of(energyInstance));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
        assertEquals("This Pokemon cannot use King's Shield this turn.", result.message());
    }

    @Test
    void validateDeclareAttack_DoubleColorlessEnergy_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Double Attack", 50, List.of(EnergyType.COLORLESS, EnergyType.COLORLESS), "");
        CardDTO activeDef = CardDTO.builder()
                .name("Pikachu")
                .attacks(List.of(attack))
                .build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        
        CardInstance dce = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Double Colorless Energy").energyType(EnergyType.COLORLESS).build());
        activePip.setAttachedEnergies(List.of(dce));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertTrue(result.valid());
    }

    @Test
    void validateDeclareAttack_RainbowEnergy_Wildcard_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Dual Beam", 60, List.of(EnergyType.LIGHTNING, EnergyType.GRASS), "");
        CardDTO activeDef = CardDTO.builder()
                .name("Pikachu")
                .attacks(List.of(attack))
                .build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        
        CardInstance rainbow = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Rainbow Energy").energyType(EnergyType.COLORLESS).build());
        CardInstance grass = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Grass Energy").energyType(EnergyType.GRASS).build());
        activePip.setAttachedEnergies(List.of(rainbow, grass));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_DoubleColorlessEnergy_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(2).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance dce = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Double Colorless Energy").energyType(EnergyType.COLORLESS).build());
        activePip.setAttachedEnergies(List.of(dce));
        player1.setActivePokemon(activePip);

        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(UUID.randomUUID());
        benchPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bulbasaur").build()));
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchPip.getInPlayId().hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateEvolve_Success() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom("Pikachu")
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        targetPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        targetPip.setTurnEnteredPlay(1);
        player1.setActivePokemon(targetPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), (long) targetId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateEvolve_NotInHand() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(UUID.randomUUID().toString(), 0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateEvolve_NotPokemon() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Super Potion")
                .supertype(CardSupertype.TRAINER)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), 0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateEvolve_BasicPokemon() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Pikachu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.BASIC)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), 0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateEvolve_TargetNotInPlay() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom("Pikachu")
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), 999L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateEvolve_FirstTurnOfGame() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);
        gameState.setFirstTurnOfGame(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom("Pikachu")
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        targetPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        player1.setActivePokemon(targetPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), (long) targetId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.CANNOT_EVOLVE_FIRST_TURN, result.errorCode());
    }

    @Test
    void validateEvolve_PlacedThisTurn() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom("Pikachu")
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        targetPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        targetPip.setTurnEnteredPlay(2);
        player1.setActivePokemon(targetPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), (long) targetId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.CANNOT_EVOLVE_YET, result.errorCode());
    }

    @Test
    void validateEvolve_EvolvesFromMismatch() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom("Charmander")
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        targetPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        targetPip.setTurnEnteredPlay(1);
        player1.setActivePokemon(targetPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), (long) targetId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateAction_ResolveMulligan_Success() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.MULLIGAN_PENDING);
        when(mulliganService.needsMulligan(player1)).thenReturn(true);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new ResolveMulligan(true));

        assertTrue(result.valid());
    }

    @Test
    void validateAction_ResolveMulligan_WrongPhase() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new ResolveMulligan(true));

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
        assertEquals("Game is not in MULLIGAN_PENDING status.", result.message());
    }

    @Test
    void validateAction_ResolveMulligan_PlayerNotInMatch() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.MULLIGAN_PENDING);

        ValidationResult result = ruleValidator.validateAction(gameState, 999L, new ResolveMulligan(true));

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
        assertEquals("Player is not in this match.", result.message());
    }

    @Test
    void validateAction_ResolveMulligan_DoNotNeedMulligan() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.MULLIGAN_PENDING);
        when(mulliganService.needsMulligan(player1)).thenReturn(false);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new ResolveMulligan(true));

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
        assertEquals("You do not need a mulligan.", result.message());
    }

    private CardDTO basicPokemon(String name) {
        return CardDTO.builder()
                .name(name)
                .supertype(CardSupertype.POKEMON)
                .subtypes(List.of("Basic"))
                .build();
    }

    @Test
    void validateSetupPlacement_Success() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);
        UUID activeId = UUID.randomUUID();
        UUID benchId = UUID.randomUUID();
        player1.getHand().add(new CardInstance(activeId, basicPokemon("Pikachu")));
        player1.getHand().add(new CardInstance(benchId, basicPokemon("Bulbasaur")));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new SetupPlacement(activeId.toString(), List.of(benchId.toString())));

        assertTrue(result.valid());
    }

    @Test
    void validateSetupPlacement_WrongStatus() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new SetupPlacement(UUID.randomUUID().toString(), List.of()));

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateSetupPlacement_ActiveNotBasic() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);
        UUID activeId = UUID.randomUUID();
        CardDTO stage1 = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .subtypes(List.of("Stage 1"))
                .build();
        player1.getHand().add(new CardInstance(activeId, stage1));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new SetupPlacement(activeId.toString(), List.of()));

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateSetupPlacement_AlreadyPlaced() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);
        player1.setActivePokemon(new PokemonInPlay());

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new SetupPlacement(UUID.randomUUID().toString(), List.of()));

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateSetupPlacement_BenchTooLarge() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);
        UUID activeId = UUID.randomUUID();
        player1.getHand().add(new CardInstance(activeId, basicPokemon("Pikachu")));

        List<String> sixBench = List.of("a", "b", "c", "d", "e", "f");
        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new SetupPlacement(activeId.toString(), sixBench));

        assertFalse(result.valid());
        assertEquals(RuleViolation.BENCH_FULL, result.errorCode());
    }

    @Test
    void validateEndTurn_AllowedInDrawPhase_WhenActiveIsNull() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEndTurn()).thenReturn(false);

        player1.setActivePokemon(null);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EndTurn());
        assertTrue(result.valid());
    }

    @Test
    void validateSurrender_Success_DuringActive() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE);
        gameState.setActivePlayerId(p2Id); // Surrendering player need not be the active one

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Surrender());

        assertTrue(result.valid());
    }

    @Test
    void validateSurrender_Success_DuringSetup() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Surrender());

        assertTrue(result.valid());
    }

    @Test
    void validateSurrender_Fails_WhenWaiting() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.WAITING);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Surrender());

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateSurrender_Fails_WhenAlreadyFinished() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.FINISHED);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Surrender());

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateSurrender_Fails_WhenPlayerNotInMatch() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE);

        ValidationResult result = ruleValidator.validateAction(gameState, 999L, new Surrender());

        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validatePlayBasicPokemon_NullSubtypes() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayBasicPokemon()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Pikachu")
                .supertype(CardSupertype.POKEMON)
                .subtypes(null)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayBasicPokemon(cardId.toString()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateEvolve_NullEvolvesFrom() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom(null)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        targetPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        targetPip.setTurnEnteredPlay(1);
        player1.setActivePokemon(targetPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new EvolvePokemon(cardId.toString(), (long) targetId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validatePlayTrainer_SupporterSuccess() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Shauna")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.SUPPORTER)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlaySupporter(cardId.toString()));
        assertTrue(result.valid());
    }

    @Test
    void validatePlayTrainer_StadiumSuccess() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Fairy Garden")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.STADIUM)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new PlayStadium(cardId.toString()));
        assertTrue(result.valid());
    }

    @Test
    void validatePlayTrainer_ToolSuccess() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canPlayTrainer()).thenReturn(true);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Muscle Band")
                .supertype(CardSupertype.TRAINER)
                .trainerSubtype(TrainerSubtype.POKEMON_TOOL)
                .build();
        player1.getHand().add(new CardInstance(cardId, cardDef));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new AttachTool(cardId.toString(), 0L));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_Paralyzed() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(0).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.PARALYZED)));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat(0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateRetreat_RetreatBlockedByEffect() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(0).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        activePip.setRetreatBlocked(true);
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat(0L));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateRetreat_ReplacementSameAsActive() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().retreatCost(0).build()));
        activePip.setConditions(new HashSet<>());
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) activeId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.BENCH_POKEMON_REQUIRED, result.errorCode());
    }

    @Test
    void validateRetreat_FairyGardenDiscount_BaseCost1() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO stadiumDef = CardDTO.builder().name("Fairy Garden").build();
        gameState.setStadiumCard(new CardInstance(UUID.randomUUID(), stadiumDef));

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(1).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance fairyEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Fairy Energy")
                .supertype(CardSupertype.ENERGY)
                .energyType(ar.edu.utn.frc.tup.piii.enums.EnergyType.FAIRY)
                .build());
        activePip.setAttachedEnergies(new ArrayList<>(List.of(fairyEnergy)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_FairyGardenDiscount_NoFairyEnergy() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO stadiumDef = CardDTO.builder().name("Fairy Garden").build();
        gameState.setStadiumCard(new CardInstance(UUID.randomUUID(), stadiumDef));

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(1).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        activePip.setAttachedEnergies(new ArrayList<>());
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.INSUFFICIENT_ENERGY, result.errorCode());
    }

    @Test
    void validateRetreat_FairyGardenDiscount_StadiumIsNull() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        gameState.setStadiumCard(null);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(1).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        activePip.setAttachedEnergies(new ArrayList<>());
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.INSUFFICIENT_ENERGY, result.errorCode());
    }

    @Test
    void validateRetreat_DoubleColorlessEnergy_RetreatCost3() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(3).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance dce = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Double Colorless Energy").energyType(EnergyType.COLORLESS).build());
        activePip.setAttachedEnergies(new ArrayList<>(List.of(dce)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertFalse(result.valid());
        assertEquals(RuleViolation.INSUFFICIENT_ENERGY, result.errorCode());
    }

    @Test
    void validateRetreat_RainbowEnergy_RetreatSuccess() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(1).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance rainbow = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Rainbow Energy").energyType(EnergyType.COLORLESS).build());
        activePip.setAttachedEnergies(new ArrayList<>(List.of(rainbow)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_EnergyTypeNull() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(1).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance nullEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Mystery Energy").energyType(null).build());
        activePip.setAttachedEnergies(new ArrayList<>(List.of(nullEnergy)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateDeclareAttack_Paralyzed() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Thunder Shock", 30, List.of(EnergyType.COLORLESS), "");
        CardDTO activeDef = CardDTO.builder().name("Pikachu").attacks(List.of(attack)).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.PARALYZED)));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateDeclareAttack_AttacksListEmpty() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").attacks(new ArrayList<>()).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateDeclareAttack_IndexNegative() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Thunder Shock", 30, List.of(EnergyType.COLORLESS), "");
        CardDTO activeDef = CardDTO.builder().name("Pikachu").attacks(List.of(attack)).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(-1));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateDeclareAttack_DisabledAttackIndexNotMatch() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack0 = new AttackDTO(1L, "Thunder Shock", 30, List.of(EnergyType.COLORLESS), "");
        AttackDTO attack1 = new AttackDTO(2L, "Slash", 20, List.of(), "");
        CardDTO activeDef = CardDTO.builder().name("Pikachu").attacks(List.of(attack0, attack1)).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        activePip.setDisabledAttackIndex(1);
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").energyType(EnergyType.FIRE).build());
        activePip.setAttachedEnergies(List.of(energy));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertTrue(result.valid());
    }

    @Test
    void validateDeclareAttack_AttackCostNull() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Free Attack", 0, null, "");
        CardDTO activeDef = CardDTO.builder().name("Pikachu").attacks(List.of(attack)).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertTrue(result.valid());
    }

    @Test
    void validateDeclareAttack_WildcardFallbackFailure() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Leaf Slash", 30, List.of(EnergyType.GRASS), "");
        CardDTO activeDef = CardDTO.builder().name("Bulbasaur").attacks(List.of(attack)).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance waterEnergy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Water Energy").energyType(EnergyType.WATER).build());
        activePip.setAttachedEnergies(List.of(waterEnergy));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.INSUFFICIENT_ENERGY, result.errorCode());
    }

    @Test
    void validateUseAbility_AbilitiesDisabled() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        activePip.setAbilitiesDisabledTurnCount(1);
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new UseAbility((long) activeId.hashCode(), 0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateUseAbility_AlreadyUsedPokemon() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        turnFlags.setUsedAbilityPokemonIds(new ArrayList<>(List.of(activeId)));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new UseAbility((long) activeId.hashCode(), 0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.ALREADY_USED_ABILITY, result.errorCode());
    }

    @Test
    void validateUseAbility_AbilitiesListNull() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(null).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new UseAbility((long) activeId.hashCode(), 0));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateUseAbility_IndexNegative() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID activeId = UUID.randomUUID();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(activeId);
        AbilityDTO ability = AbilityDTO.builder().name("Mystical Fire").build();
        CardDTO cardDef = CardDTO.builder().name("Delphox").abilities(List.of(ability)).build();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new UseAbility((long) activeId.hashCode(), -1));
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void validateUseAbility_ResolveTargetOpponentAndSource() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canUseAbility()).thenReturn(true);

        UUID aromatisseId = UUID.randomUUID();
        PokemonInPlay aromatissePip = new PokemonInPlay();
        aromatissePip.setInPlayId(aromatisseId);
        AbilityDTO ability = AbilityDTO.builder().name("Sample Ability").build();
        CardDTO cardDef = CardDTO.builder().name("Sample Card").abilities(List.of(ability)).build();
        aromatissePip.setBaseCard(new CardInstance(UUID.randomUUID(), cardDef));
        player1.setActivePokemon(aromatissePip);

        UUID sourceId = UUID.randomUUID();
        PokemonInPlay sourcePip = new PokemonInPlay();
        sourcePip.setInPlayId(sourceId);
        player1.getBench().add(sourcePip);

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        player2.getBench().add(targetPip);

        when(cardEffectStrategyResolver.resolve(cardDef)).thenReturn(cardEffectStrategy);
        when(cardEffectStrategy.validate(gameState, p1Id, cardDef, targetId, sourceId)).thenReturn(ValidationResult.ok());

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new UseAbility((long) aromatisseId.hashCode(), 0, (long) sourceId.hashCode(), (long) targetId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateSetupPlacement_BenchCardIdsNull() {
        gameState.setStatus(ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT);
        UUID activeId = UUID.randomUUID();
        player1.getHand().add(new CardInstance(activeId, basicPokemon("Pikachu")));

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id,
                new SetupPlacement(activeId.toString(), null));

        assertTrue(result.valid());
    }

    @Test
    void findPokemonInPlay_BenchIndex() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttachEnergy()).thenReturn(true);

        UUID energyId = UUID.randomUUID();
        CardDTO energyDef = CardDTO.builder().name("Fire Energy").supertype(CardSupertype.ENERGY).build();
        player1.getHand().add(new CardInstance(energyId, energyDef));

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        benchPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Bulbasaur").build()));
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new AttachEnergy(energyId.toString(), 0L));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_AllowedWhenPoisonedOrBurnedOrConfused() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(0).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.POISONED, SpecialCondition.BURNED, SpecialCondition.CONFUSED)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertTrue(result.valid());
    }

    @Test
    void validateDeclareAttack_AllowedWhenPoisonedOrBurnedOrConfused() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canAttack()).thenReturn(true);

        AttackDTO attack = new AttackDTO(1L, "Thunder Shock", 30, List.of(EnergyType.COLORLESS), "");
        CardDTO activeDef = CardDTO.builder().name("Pikachu").attacks(List.of(attack)).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>(List.of(SpecialCondition.POISONED, SpecialCondition.BURNED, SpecialCondition.CONFUSED)));
        CardInstance energyInstance = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Energy").energyType(EnergyType.FIRE).build());
        activePip.setAttachedEnergies(List.of(energyInstance));
        player1.setActivePokemon(activePip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new DeclareAttack(0));
        assertTrue(result.valid());
    }

    @Test
    void validateRetreat_FailsWhenAttachedCardsAreNotEnergy() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canRetreat()).thenReturn(true);

        CardDTO activeDef = CardDTO.builder().name("Pikachu").retreatCost(1).build();
        PokemonInPlay activePip = new PokemonInPlay();
        activePip.setInPlayId(UUID.randomUUID());
        activePip.setBaseCard(new CardInstance(UUID.randomUUID(), activeDef));
        activePip.setConditions(new HashSet<>());

        CardInstance pokemonCardInstance = new CardInstance(UUID.randomUUID(), CardDTO.builder()
                .name("Bulbasaur")
                .supertype(CardSupertype.POKEMON)
                .build());
        activePip.setAttachedEnergies(new ArrayList<>(List.of(pokemonCardInstance)));
        player1.setActivePokemon(activePip);

        UUID benchId = UUID.randomUUID();
        PokemonInPlay benchPip = new PokemonInPlay();
        benchPip.setInPlayId(benchId);
        player1.getBench().add(benchPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p1Id, new Retreat((long) benchId.hashCode()));
        assertFalse(result.valid(), "Should fail retreat validation because only Energy cards can satisfy retreat costs");
        assertEquals(RuleViolation.INSUFFICIENT_ENERGY, result.errorCode());
    }

    @Test
    void validateEvolve_FailsOnPlayer2FirstTurn() {
        when(turnManager.currentPhaseState(gameState)).thenReturn(turnPhaseState);
        when(turnPhaseState.canEvolve()).thenReturn(true);
        
        gameState.setFirstTurnOfGame(false);
        gameState.setTurnNumber(2);
        gameState.setActivePlayerId(p2Id);

        UUID cardId = UUID.randomUUID();
        CardDTO cardDef = CardDTO.builder()
                .name("Raichu")
                .supertype(CardSupertype.POKEMON)
                .stage(PokemonStage.STAGE_1)
                .evolvesFrom("Pikachu")
                .build();
        player2.getHand().add(new CardInstance(cardId, cardDef));

        UUID targetId = UUID.randomUUID();
        PokemonInPlay targetPip = new PokemonInPlay();
        targetPip.setInPlayId(targetId);
        targetPip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Pikachu").build()));
        targetPip.setTurnEnteredPlay(0);
        player2.setActivePokemon(targetPip);

        ValidationResult result = ruleValidator.validateAction(gameState, p2Id, new EvolvePokemon(cardId.toString(), (long) targetId.hashCode()));
        assertFalse(result.valid(), "Player 2 should not be allowed to evolve on their first turn of the game");
        assertEquals(RuleViolation.CANNOT_EVOLVE_FIRST_TURN, result.errorCode());
    }
}
