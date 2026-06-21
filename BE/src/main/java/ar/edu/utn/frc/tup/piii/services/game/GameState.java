package ar.edu.utn.frc.tup.piii.services.game;


import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.enums.VictoryType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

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
    private CardInstance stadiumCard;
    private TurnFlags turnFlags = new TurnFlags();
    private boolean isFirstTurnOfGame;
    private String coinFlipResult;
    private Long winnerId;
    private VictoryType victoryType;

    public List<PokemonInPlay> getActivePokemonsInPlay() {
        List<PokemonInPlay> actives = new ArrayList<>();
        if (player1State != null && player1State.getActivePokemon() != null) {
            actives.add(player1State.getActivePokemon());
        }
        if (player2State != null && player2State.getActivePokemon() != null) {
            actives.add(player2State.getActivePokemon());
        }
        return actives;
    }
}
