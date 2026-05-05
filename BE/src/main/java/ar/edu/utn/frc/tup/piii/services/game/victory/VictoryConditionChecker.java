package ar.edu.utn.frc.tup.piii.services.game.victory;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryType;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class VictoryConditionChecker {

    public Optional<VictoryResult> check(GameState state) {
        boolean p1PrizeWin = checkPrizesWin(state.getPlayer1State());
        boolean p2PrizeWin = checkPrizesWin(state.getPlayer2State());
        
        boolean p1KnockoutWin = checkKnockoutWin(state.getPlayer2State()); // p1 wins if p2 has no pokemon
        boolean p2KnockoutWin = checkKnockoutWin(state.getPlayer1State()); // p2 wins if p1 has no pokemon

        boolean p1Wins = p1PrizeWin || p1KnockoutWin;
        boolean p2Wins = p2PrizeWin || p2KnockoutWin;

        return checkSuddenDeath(p1Wins, p2Wins, state);
    }

    private boolean checkPrizesWin(PlayerState player) {
        return player != null && player.getPrizeCards() <= 0;
    }

    private boolean checkKnockoutWin(PlayerState opponent) {
        return opponent != null && !opponent.hasPokemonInPlay();
    }

    private boolean checkDeckOutWin(GameState state) {
        // Stub: Not implemented in MVP yet, we need Deck to count cards.
        return false;
    }

    private Optional<VictoryResult> checkSuddenDeath(boolean p1Wins, boolean p2Wins, GameState state) {
        if (p1Wins && p2Wins) {
            return Optional.of(new VictoryResult(null, VictoryType.SUDDEN_DEATH));
        }
        if (p1Wins) {
            VictoryType type = checkPrizesWin(state.getPlayer1State()) ? VictoryType.PRIZES : VictoryType.KNOCKOUT_NO_BENCH;
            return Optional.of(new VictoryResult(state.getPlayer1State().getUserId(), type));
        }
        if (p2Wins) {
            VictoryType type = checkPrizesWin(state.getPlayer2State()) ? VictoryType.PRIZES : VictoryType.KNOCKOUT_NO_BENCH;
            return Optional.of(new VictoryResult(state.getPlayer2State().getUserId(), type));
        }
        return Optional.empty();
    }
}

