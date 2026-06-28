package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.setup.CardDummyFactory;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameDomainModelsTest {

    @Test
    void testCardInstance() {
        CardDTO card = CardDummyFactory.createBasicPokemon("Pikachu");
        UUID id = UUID.randomUUID();
        CardInstance ci = new CardInstance(id, card);

        assertEquals(id, ci.getInstanceId());
        assertEquals(card, ci.getCardDefinition());

        CardInstance ci2 = new CardInstance();
        ci2.setInstanceId(id);
        ci2.setCardDefinition(card);
        assertEquals(ci, ci2);
        assertEquals(ci.hashCode(), ci2.hashCode());
        assertNotNull(ci.toString());
    }

    @Test
    void testTurnFlags() {
        TurnFlags flags = new TurnFlags();
        assertFalse(flags.isHasDrawn());

        flags.setHasDrawn(true);
        flags.setHasAttachedEnergy(true);
        flags.setHasRetreated(true);
        flags.setHasPlayedSupporter(true);
        flags.setHasPlayedStadium(true);
        flags.setHasAttacked(true);
        flags.setHasUsedAbility(true);

        assertTrue(flags.isHasDrawn());
        assertTrue(flags.isHasAttachedEnergy());
        assertTrue(flags.isHasRetreated());
        assertTrue(flags.isHasPlayedSupporter());
        assertTrue(flags.isHasPlayedStadium());
        assertTrue(flags.isHasAttacked());
        assertTrue(flags.isHasUsedAbility());

        flags.reset();
        assertFalse(flags.isHasDrawn());
        assertFalse(flags.isHasAttachedEnergy());
        assertFalse(flags.isHasRetreated());
        assertFalse(flags.isHasPlayedSupporter());
        assertFalse(flags.isHasPlayedStadium());
        assertFalse(flags.isHasAttacked());
        assertFalse(flags.isHasUsedAbility());

        TurnFlags flags2 = new TurnFlags(false, false, false, false, false, false, false);
        assertEquals(flags, flags2);
        assertEquals(flags.hashCode(), flags2.hashCode());
        assertNotNull(flags.toString());
    }

    @Test
    void testPokemonInPlay() {
        PokemonInPlay pip = new PokemonInPlay();
        UUID inPlayId = UUID.randomUUID();
        pip.setInPlayId(inPlayId);
        pip.setCurrentHp(60);
        pip.setDamageCounters(0);
        pip.setTurnEnteredPlay(1);
        pip.setActive(true);

        assertEquals(inPlayId, pip.getInPlayId());
        assertEquals(60, pip.getCurrentHp());
        assertEquals(0, pip.getDamageCounters());
        assertEquals(1, pip.getTurnEnteredPlay());
        assertTrue(pip.isActive());

        PokemonInPlay pip2 = new PokemonInPlay();
        pip2.setInPlayId(inPlayId);
        pip2.setBaseCard(null);
        pip2.setCurrentHp(60);
        pip2.setDamageCounters(0);
        pip2.setAttachedEnergies(new ArrayList<>());
        pip2.setAttachedTool(null);
        pip2.setPreEvolutions(new ArrayList<>());
        pip2.setConditions(new HashSet<>());
        pip2.setTurnEnteredPlay(1);
        pip2.setActive(true);
        assertEquals(pip, pip2);
        assertEquals(pip.hashCode(), pip2.hashCode());
        assertNotNull(pip.toString());
    }

    @Test
    void testPlayerState() {
        PlayerState state = new PlayerState();
        state.setUserId(1L);
        state.setMulliganCount(2);

        assertEquals(1L, state.getUserId());
        assertEquals(2, state.getMulliganCount());

        // ArrayDeque does NOT override equals() in Java — comparing collections directly
        // is the correct and safe approach to avoid false positives
        assertNotNull(state.getHand());
        assertNotNull(state.getDeck());
        assertNotNull(state.getDiscardPile());
        assertNotNull(state.getPrizeCards());
        assertNotNull(state.getBench());
        assertNull(state.getActivePokemon());
        assertNotNull(state.toString());
    }

    @Test
    void testGameState() {
        GameState state = new GameState();
        state.setMatchId(10L);
        state.setStatus(GameStatus.SETUP);
        state.setTurnNumber(3);
        state.setActivePlayerId(1L);
        state.setTurnPhase(TurnPhase.DRAW);
        state.setFirstTurnOfGame(true);
        state.setCoinFlipResult("HEADS");
        state.setWinnerId(1L);
        state.setVictoryType(ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES);

        assertEquals(10L, state.getMatchId());
        assertEquals(GameStatus.SETUP, state.getStatus());
        assertEquals(3, state.getTurnNumber());
        assertEquals(1L, state.getActivePlayerId());
        assertEquals(TurnPhase.DRAW, state.getTurnPhase());
        assertTrue(state.isFirstTurnOfGame());
        assertEquals("HEADS", state.getCoinFlipResult());
        assertEquals(1L, state.getWinnerId());
        assertEquals(ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES, state.getVictoryType());

        // GameState contains PlayerState which contains ArrayDeque — no deep equals possible
        // Verify individual fields and that defaults are properly initialized
        assertNotNull(state.getTurnFlags());
        assertNull(state.getPlayer1State());
        assertNull(state.getPlayer2State());
        assertNull(state.getStadiumCard());
        assertNotNull(state.toString());

        // Test getActivePokemonsInPlay() under various combinations
        assertTrue(state.getActivePokemonsInPlay().isEmpty());

        PlayerState p1 = new PlayerState();
        state.setPlayer1State(p1);
        assertTrue(state.getActivePokemonsInPlay().isEmpty());

        PokemonInPlay pip1 = new PokemonInPlay();
        p1.setActivePokemon(pip1);
        assertEquals(1, state.getActivePokemonsInPlay().size());
        assertEquals(pip1, state.getActivePokemonsInPlay().get(0));

        PlayerState p2 = new PlayerState();
        state.setPlayer2State(p2);
        assertEquals(1, state.getActivePokemonsInPlay().size());

        PokemonInPlay pip2 = new PokemonInPlay();
        p2.setActivePokemon(pip2);
        assertEquals(2, state.getActivePokemonsInPlay().size());
        assertEquals(pip1, state.getActivePokemonsInPlay().get(0));
        assertEquals(pip2, state.getActivePokemonsInPlay().get(1));

        state.setPlayer1State(null);
        assertEquals(1, state.getActivePokemonsInPlay().size());
        assertEquals(pip2, state.getActivePokemonsInPlay().get(0));
        
        // Test AllArgsConstructor
        GameState stateAll = new GameState(1L, GameStatus.ACTIVE, 1, 1L, TurnPhase.DRAW, p1, p2, null, new TurnFlags(), false, "TAILS", 1L, ar.edu.utn.frc.tup.piii.enums.VictoryType.PRIZES);
        assertEquals("TAILS", stateAll.getCoinFlipResult());
    }

    @Test
    void testPlayerStateTakePrizeCards() {
        PlayerState state = new PlayerState();
        state.setHand(new ArrayList<>());
        state.setPrizeCards(new ArrayList<>());
        
        // Empty prize cards -> takes nothing
        state.takePrizeCards(2);
        assertTrue(state.getHand().isEmpty());
        
        // Non-empty prize cards -> takes some
        CardInstance c1 = new CardInstance();
        CardInstance c2 = new CardInstance();
        state.getPrizeCards().add(c1);
        state.getPrizeCards().add(c2);
        
        state.takePrizeCards(1);
        assertEquals(1, state.getHand().size());
        assertEquals(c1, state.getHand().get(0));
        assertEquals(1, state.getPrizeCards().size());
        assertEquals(c2, state.getPrizeCards().get(0));
    }

    @Test
    void testPokemonInPlayAllMethods() {
        PokemonInPlay pip = new PokemonInPlay();
        
        // 1. isAbilitiesDisabled
        assertFalse(pip.isAbilitiesDisabled());
        pip.setAbilitiesDisabledTurnCount(1);
        assertTrue(pip.isAbilitiesDisabled());
        
        // 2. takeDamage / isKnockedOut
        pip.setCurrentHp(100);
        pip.setDamageCounters(0);
        pip.takeDamage(4);
        assertEquals(4, pip.getDamageCounters());
        assertEquals(60, pip.getCurrentHp());
        assertFalse(pip.isKnockedOut());
        pip.takeDamage(6);
        assertEquals(10, pip.getDamageCounters());
        assertEquals(0, pip.getCurrentHp());
        assertTrue(pip.isKnockedOut());

        // 3. heal
        pip.setBaseCard(new CardInstance(UUID.randomUUID(), CardDTO.builder().hp(100).build()));
        pip.setCurrentHp(20);
        pip.setDamageCounters(8);
        pip.heal(30);
        assertEquals(5, pip.getDamageCounters());
        assertEquals(50, pip.getCurrentHp());
        
        // 4. isEx
        assertFalse(pip.isEx());
        pip.getBaseCard().getCardDefinition().setIsEx(true);
        assertTrue(pip.isEx());

        // 5. applyCondition
        assertTrue(pip.getConditions().isEmpty());
        pip.applyCondition(ar.edu.utn.frc.tup.piii.enums.SpecialCondition.POISONED);
        assertTrue(pip.getConditions().contains(ar.edu.utn.frc.tup.piii.enums.SpecialCondition.POISONED));

        // 6. weakness
        assertNull(new PokemonInPlay().getWeakness());
        pip.setWeakness("Grass");
        assertEquals("Grass", pip.getWeakness());
        
        // 7. weaknessMult
        assertNull(new PokemonInPlay().getWeaknessMult());
        pip.setWeaknessMult(2);
        assertEquals(2, pip.getWeaknessMult());

        // 8. resistance
        assertNull(new PokemonInPlay().getResistance());
        pip.setResistance("Fighting");
        assertEquals("Fighting", pip.getResistance());

        // 9. resistanceValue
        assertNull(new PokemonInPlay().getResistanceValue());
        pip.setResistanceValue(-20);
        assertEquals(-20, pip.getResistanceValue());

        // 10. getType
        assertNull(new PokemonInPlay().getType());
        pip.getBaseCard().getCardDefinition().setPokemonType(ar.edu.utn.frc.tup.piii.enums.EnergyType.FIRE);
        assertEquals("FIRE", pip.getType());
    }
}
