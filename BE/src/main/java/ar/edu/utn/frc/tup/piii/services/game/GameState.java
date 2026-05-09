package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameState {
    private Long matchId;
    private GameStatus status;
    private int turnNumber;
    private Long activePlayerId;
    private TurnPhase turnPhase;
    private PlayerState player1State;
    private PlayerState player2State;
    private CardDTO stadiumCard;
    private TurnFlags turnFlags = new TurnFlags();
    private boolean isFirstTurnOfGame;
}
