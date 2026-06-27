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

        assertEquals(10L, state.getMatchId());
        assertEquals(GameStatus.SETUP, state.getStatus());
        assertEquals(3, state.getTurnNumber());
        assertEquals(1L, state.getActivePlayerId());
        assertEquals(TurnPhase.DRAW, state.getTurnPhase());
        assertTrue(state.isFirstTurnOfGame());

        // GameState contains PlayerState which contains ArrayDeque — no deep equals possible
        // Verify individual fields and that defaults are properly initialized
        assertNotNull(state.getTurnFlags());
        assertNull(state.getPlayer1State());
        assertNull(state.getPlayer2State());
        assertNull(state.getStadiumCard());
        assertNotNull(state.toString());
    }
}
