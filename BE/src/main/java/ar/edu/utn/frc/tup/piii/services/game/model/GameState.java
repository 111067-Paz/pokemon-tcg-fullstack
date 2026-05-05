package ar.edu.utn.frc.tup.piii.services.game.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GameState {
    private Long matchId;
    private GameStatus status;
    private int turnNumber;
    private Long activePlayerId;
    private PlayerState player1State;
    private PlayerState player2State;

    public GameState(Long matchId, PlayerState player1State, PlayerState player2State) {
        this.matchId = matchId;
        this.status = GameStatus.ACTIVE;
        this.player1State = player1State;
        this.player2State = player2State;
        this.turnNumber = 1;
    }

    public PlayerState getPlayerState(Long playerId) {
        if (player1State != null && player1State.getUserId().equals(playerId)) {
            return player1State;
        }
        if (player2State != null && player2State.getUserId().equals(playerId)) {
            return player2State;
        }
        throw new IllegalArgumentException("Player not found in state: " + playerId);
    }
    
    public PlayerState getOpponentState(Long playerId) {
        if (player1State != null && player1State.getUserId().equals(playerId)) {
            return player2State;
        }
        if (player2State != null && player2State.getUserId().equals(playerId)) {
            return player1State;
        }
        throw new IllegalArgumentException("Player not found in state: " + playerId);
    }
}

