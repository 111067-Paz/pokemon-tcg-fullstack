package ar.edu.utn.frc.tup.piii.dtos.game;

import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import ar.edu.utn.frc.tup.piii.services.game.TurnFlags;

public record GameStateDTO(
    Long matchId,
    GameStatus status,
    int turnNumber,
    Long activePlayerId,
    TurnPhase turnPhase,
    PlayerViewDTO myView,
    OpponentViewDTO opponentView,
    boolean isFirstTurnOfGame,
    String coinFlipResult,
    TurnFlags turnFlags,
    Long winnerId,
    VictoryType victoryType
) {}
