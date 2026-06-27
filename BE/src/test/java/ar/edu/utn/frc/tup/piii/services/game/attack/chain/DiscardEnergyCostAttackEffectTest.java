package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DiscardEnergyCostAttackEffectTest {

    private DiscardEnergyCostAttackEffect strategy;
    private GameState gameState;
    private PlayerState player1;
    private PlayerState player2;
    private PokemonInPlay attacker;

    @BeforeEach
    void setUp() {
        strategy = new DiscardEnergyCostAttackEffect();

        gameState = new GameState();
        player1 = new PlayerState();
        player1.setUserId(1L);
        player2 = new PlayerState();
        player2.setUserId(2L);
        gameState.setPlayer1State(player1);
        gameState.setPlayer2State(player2);
        gameState.setActivePlayerId(1L);

        attacker = new PokemonInPlay(UUID.randomUUID(),
                new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Slugma").hp(60).build()),
                60, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, true);
        PokemonInPlay defender = new PokemonInPlay(UUID.randomUUID(),
                new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Defender").hp(100).build()),
                100, 0, new ArrayList<>(), null, new ArrayList<>(), new HashSet<>(), 0, false);

        player1.setActivePokemon(attacker);
        player2.setActivePokemon(defender);
    }

    private CardInstance energy(EnergyType type) {
        return new CardInstance(UUID.randomUUID(),
                CardDTO.builder().name(type.name() + " Energy").supertype(CardSupertype.ENERGY).energyType(type).build());
    }

    @Test
    void supports_onlyDiscardCostAttackNames() {
        assertTrue(strategy.supports("Flamethrower"));
        assertTrue(strategy.supports("Thunderbolt"));
        assertTrue(strategy.supports("Flare Blitz"));
        assertFalse(strategy.supports("Scratch"));
        assertFalse(strategy.supports(null));
    }

    @Test
    void execute_discardsAnySingleEnergy_whenEffectIsAnyEnergy() {
        attacker.getAttachedEnergies().add(energy(EnergyType.FIRE));
        attacker.getAttachedEnergies().add(energy(EnergyType.WATER));

        // Slugma's Flamethrower: any energy
        AttackContext ctx = new AttackContext(gameState, 1L, "Flamethrower", 30,
                "Discard an Energy attached to this Pokémon.");
        strategy.execute(ctx);

        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(1, player1.getDiscardPile().size());
    }

    @Test
    void execute_discardsOnlySpecificType_whenEffectNamesType() {
        attacker.getAttachedEnergies().add(energy(EnergyType.WATER));
        attacker.getAttachedEnergies().add(energy(EnergyType.FIRE));

        // Simisear's Flamethrower: a Fire Energy specifically
        AttackContext ctx = new AttackContext(gameState, 1L, "Flamethrower", 60,
                "Discard a Fire Energy attached to this Pokémon.");
        strategy.execute(ctx);

        assertEquals(1, attacker.getAttachedEnergies().size());
        // The remaining one must be the Water energy (the Fire one was discarded)
        assertEquals(EnergyType.WATER, attacker.getAttachedEnergies().get(0).getCardDefinition().getEnergyType());
        assertEquals(1, player1.getDiscardPile().size());
    }

    @Test
    void execute_discardsAllMatchingType_whenEffectSaysAll() {
        attacker.getAttachedEnergies().add(energy(EnergyType.FIRE));
        attacker.getAttachedEnergies().add(energy(EnergyType.FIRE));
        attacker.getAttachedEnergies().add(energy(EnergyType.WATER));

        // Talonflame's Flare Blitz: discard all Fire Energy
        AttackContext ctx = new AttackContext(gameState, 1L, "Flare Blitz", 130,
                "Discard all Fire Energy attached to this Pokémon.");
        strategy.execute(ctx);

        assertEquals(1, attacker.getAttachedEnergies().size());
        assertEquals(EnergyType.WATER, attacker.getAttachedEnergies().get(0).getCardDefinition().getEnergyType());
        assertEquals(2, player1.getDiscardPile().size());
    }

    @Test
    void execute_isNoOp_whenNoMatchingEnergyAttached() {
        attacker.getAttachedEnergies().add(energy(EnergyType.WATER));

        AttackContext ctx = new AttackContext(gameState, 1L, "Flare Blitz", 130,
                "Discard all Fire Energy attached to this Pokémon.");
        strategy.execute(ctx);

        assertEquals(1, attacker.getAttachedEnergies().size());
        assertTrue(player1.getDiscardPile().isEmpty());
    }

    @Test
    void execute_isNoOp_whenAttackFailed() {
        attacker.getAttachedEnergies().add(energy(EnergyType.FIRE));

        AttackContext ctx = new AttackContext(gameState, 1L, "Thunderbolt", 50,
                "Discard all Energy attached to this Pokémon.");
        ctx.setAttackFailed(true);
        strategy.execute(ctx);

        assertEquals(1, attacker.getAttachedEnergies().size());
        assertTrue(player1.getDiscardPile().isEmpty());
    }

    @Test
    void isPreDamage_isFalse_resolvesAfterDamage() {
        assertFalse(strategy.isPreDamage());
    }
}
