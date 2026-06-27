package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StanceChangeTest {

    private StanceChangeStrategy strategy;
    private GameState gameState;
    private PlayerState player1;
    private PokemonInPlay aegislashPlay;
    private CardInstance aegislashHand;
    private CardInstance pikachuHand;

    @BeforeEach
    void setUp() {
        strategy = new StanceChangeStrategy();
        gameState = new GameState();

        player1 = new PlayerState();
        player1.setUserId(1L);
        player1.setHand(new ArrayList<>());
        player1.setBench(new ArrayList<>());
        player1.setDiscardPile(new ArrayList<>());

        PlayerState player2 = new PlayerState();
        player2.setUserId(2L);

        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setTurnFlags(new TurnFlags());

        // Setup Aegislash in play
        AbilityDTO ability = new AbilityDTO(1L, "Stance Change", "Ability", "Swap", true);
        CardDTO aegislashPlayDTO = CardDTO.builder()
                .name("Aegislash")
                .hp(140)
                .supertype(CardSupertype.POKEMON)
                .abilities(List.of(ability))
                .build();
        aegislashPlay = new PokemonInPlay(
                UUID.randomUUID(),
                new CardInstance(UUID.randomUUID(), aegislashPlayDTO),
                140,
                0,
                new ArrayList<>(),
                null,
                new ArrayList<>(),
                new HashSet<>(),
                0,
                true
        );
        player1.setActivePokemon(aegislashPlay);

        // Setup Aegislash card in hand
        CardDTO aegislashHandDTO = CardDTO.builder()
                .name("Aegislash")
                .hp(140)
                .supertype(CardSupertype.POKEMON)
                .abilities(List.of(ability))
                .build();
        aegislashHand = new CardInstance(UUID.randomUUID(), aegislashHandDTO);
        player1.getHand().add(aegislashHand);

        // Setup Pikachu card in hand
        CardDTO pikachuDTO = CardDTO.builder()
                .name("Pikachu")
                .hp(60)
                .supertype(CardSupertype.POKEMON)
                .build();
        pikachuHand = new CardInstance(UUID.randomUUID(), pikachuDTO);
        player1.getHand().add(pikachuHand);
    }

    @Test
    void testSupports() {
        AbilityDTO ability = new AbilityDTO(1L, "Stance Change", "Ability", "Swap", true);
        CardDTO cardWithAbility = CardDTO.builder().name("Aegislash").abilities(List.of(ability)).build();
        CardDTO cardWithoutAbility = CardDTO.builder().name("Pikachu").build();

        assertTrue(strategy.supports(cardWithAbility));
        assertFalse(strategy.supports(cardWithoutAbility));
        assertFalse(strategy.supports(null));
    }

    @Test
    void testIsTurnLimitBypassed() {
        assertTrue(strategy.isTurnLimitBypassed());
    }

    @Test
    void testValidateSuccess() {
        ValidationResult result = strategy.validate(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                aegislashHand.getInstanceId(),
                aegislashPlay.getInPlayId()
        );
        assertTrue(result.valid());
    }

    @Test
    void testValidateMissingTargetId() {
        ValidationResult result = strategy.validate(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                null,
                aegislashPlay.getInPlayId()
        );
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void testValidateMissingSourceId() {
        player1.setActivePokemon(null);
        ValidationResult result = strategy.validate(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                aegislashHand.getInstanceId(),
                null
        );
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void testValidateNullSourceIdResolvesToActiveAegislash() {
        ValidationResult result = strategy.validate(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                aegislashHand.getInstanceId(),
                null
        );
        assertTrue(result.valid());
    }

    @Test
    void testValidateCardNotInHand() {
        ValidationResult result = strategy.validate(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                UUID.randomUUID(),
                aegislashPlay.getInPlayId()
        );
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void testValidateNotAegislash() {
        ValidationResult result = strategy.validate(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                pikachuHand.getInstanceId(),
                aegislashPlay.getInPlayId()
        );
        assertFalse(result.valid());
        assertEquals(RuleViolation.WRONG_PHASE, result.errorCode());
    }

    @Test
    void testValidateAlreadyUsedAbility() {
        gameState.getTurnFlags().getUsedAbilityPokemonIds().add(aegislashPlay.getInPlayId());

        ValidationResult result = strategy.validate(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                aegislashHand.getInstanceId(),
                aegislashPlay.getInPlayId()
        );
        assertFalse(result.valid());
        assertEquals(RuleViolation.ALREADY_USED_ABILITY, result.errorCode());
    }

    @Test
    void testExecuteSwapsCardsAndPreservesState() {
        // Setup attached energy & damage counters in play Aegislash
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Metal Energy").supertype(CardSupertype.ENERGY).build());
        aegislashPlay.getAttachedEnergies().add(energy);
        aegislashPlay.takeDamage(3); // 30 damage, HP becomes 110

        UUID oldInPlayCardId = aegislashPlay.getBaseCard().getInstanceId();

        strategy.execute(
                gameState,
                1L,
                aegislashPlay.getBaseCard().getCardDefinition(),
                aegislashHand.getInstanceId(),
                aegislashPlay.getInPlayId()
        );

        // Verify the swap
        assertEquals(aegislashHand, aegislashPlay.getBaseCard());
        assertTrue(player1.getHand().stream().anyMatch(c -> c.getInstanceId().equals(oldInPlayCardId)));
        assertFalse(player1.getHand().contains(aegislashHand));

        // State preserved
        assertEquals(110, aegislashPlay.getCurrentHp());
        assertEquals(3, aegislashPlay.getDamageCounters());
        assertEquals(1, aegislashPlay.getAttachedEnergies().size());
        assertEquals(energy, aegislashPlay.getAttachedEnergies().get(0));

        // Turn flag updated
        assertTrue(gameState.getTurnFlags().getUsedAbilityPokemonIds().contains(aegislashPlay.getInPlayId()));
    }
}
