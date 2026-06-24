package ar.edu.utn.frc.tup.piii.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchStatusTest {

    @Test
    void testMatchStatusValues() {
        assertEquals(7, MatchStatus.values().length);
        assertEquals(MatchStatus.WAITING, MatchStatus.valueOf("WAITING"));
        assertEquals(MatchStatus.SETUP, MatchStatus.valueOf("SETUP"));
        assertEquals(MatchStatus.COIN_FLIP_PENDING, MatchStatus.valueOf("COIN_FLIP_PENDING"));
        assertEquals(MatchStatus.MULLIGAN_PENDING, MatchStatus.valueOf("MULLIGAN_PENDING"));
        assertEquals(MatchStatus.SETUP_PLACEMENT, MatchStatus.valueOf("SETUP_PLACEMENT"));
        assertEquals(MatchStatus.ACTIVE, MatchStatus.valueOf("ACTIVE"));
        assertEquals(MatchStatus.FINISHED, MatchStatus.valueOf("FINISHED"));
    }
}

class TurnPhaseTest {

    @Test
    void testTurnPhaseValues() {
        assertEquals(4, TurnPhase.values().length);
        assertEquals(TurnPhase.DRAW, TurnPhase.valueOf("DRAW"));
        assertEquals(TurnPhase.MAIN, TurnPhase.valueOf("MAIN"));
        assertEquals(TurnPhase.ATTACK, TurnPhase.valueOf("ATTACK"));
        assertEquals(TurnPhase.BETWEEN_TURNS, TurnPhase.valueOf("BETWEEN_TURNS"));
    }
}

class VictoryTypeTest {

    @Test
    void testVictoryTypeValues() {
        assertEquals(4, VictoryType.values().length);
        assertEquals(VictoryType.PRIZES, VictoryType.valueOf("PRIZES"));
        assertEquals(VictoryType.KNOCKOUT_NO_BENCH, VictoryType.valueOf("KNOCKOUT_NO_BENCH"));
        assertEquals(VictoryType.DECK_OUT, VictoryType.valueOf("DECK_OUT"));
        assertEquals(VictoryType.SUDDEN_DEATH, VictoryType.valueOf("SUDDEN_DEATH"));
    }
}

class GameActionTypeTest {

    @Test
    void testGameActionTypeValues() {
        assertEquals(20, GameActionType.values().length);
        assertEquals(GameActionType.DRAW_CARD, GameActionType.valueOf("DRAW_CARD"));
        assertEquals(GameActionType.PLAY_BASIC_POKEMON, GameActionType.valueOf("PLAY_BASIC_POKEMON"));
        assertEquals(GameActionType.EVOLVE_POKEMON, GameActionType.valueOf("EVOLVE_POKEMON"));
        assertEquals(GameActionType.ATTACH_ENERGY, GameActionType.valueOf("ATTACH_ENERGY"));
        assertEquals(GameActionType.PLAY_ITEM, GameActionType.valueOf("PLAY_ITEM"));
        assertEquals(GameActionType.PLAY_SUPPORTER, GameActionType.valueOf("PLAY_SUPPORTER"));
        assertEquals(GameActionType.PLAY_STADIUM, GameActionType.valueOf("PLAY_STADIUM"));
        assertEquals(GameActionType.ATTACH_TOOL, GameActionType.valueOf("ATTACH_TOOL"));
        assertEquals(GameActionType.RETREAT_POKEMON, GameActionType.valueOf("RETREAT_POKEMON"));
        assertEquals(GameActionType.USE_ABILITY, GameActionType.valueOf("USE_ABILITY"));
        assertEquals(GameActionType.DECLARE_ATTACK, GameActionType.valueOf("DECLARE_ATTACK"));
        assertEquals(GameActionType.END_TURN, GameActionType.valueOf("END_TURN"));
        assertEquals(GameActionType.PRIZE_TAKEN, GameActionType.valueOf("PRIZE_TAKEN"));
        assertEquals(GameActionType.KNOCKOUT, GameActionType.valueOf("KNOCKOUT"));
        assertEquals(GameActionType.MULLIGAN, GameActionType.valueOf("MULLIGAN"));
        assertEquals(GameActionType.GAME_START, GameActionType.valueOf("GAME_START"));
        assertEquals(GameActionType.RETREAT, GameActionType.valueOf("RETREAT"));
        assertEquals(GameActionType.GAME_END, GameActionType.valueOf("GAME_END"));
        assertEquals(GameActionType.MULLIGAN_DECISION, GameActionType.valueOf("MULLIGAN_DECISION"));
        assertEquals(GameActionType.SETUP_PLACEMENT, GameActionType.valueOf("SETUP_PLACEMENT"));
    }
}