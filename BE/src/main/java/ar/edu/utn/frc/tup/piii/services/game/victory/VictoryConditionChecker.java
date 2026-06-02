package ar.edu.utn.frc.tup.piii.services.game.victory;

import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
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

        boolean p1DeckOutWin = checkDeckOutWin(state.getPlayer2State()); // p1 wins if p2 has no cards in deck
        boolean p2DeckOutWin = checkDeckOutWin(state.getPlayer1State()); // p2 wins if p1 has no cards in deck

        boolean p1Wins = p1PrizeWin || p1KnockoutWin || p1DeckOutWin;
        boolean p2Wins = p2PrizeWin || p2KnockoutWin || p2DeckOutWin;

        return checkSuddenDeath(p1Wins, p2Wins, state, p1PrizeWin, p2PrizeWin, p1KnockoutWin, p2KnockoutWin, p1DeckOutWin, p2DeckOutWin);
    }

    private boolean checkPrizesWin(PlayerState player) {
        return player != null && player.getPrizeCards().isEmpty();
    }

    private boolean checkKnockoutWin(PlayerState opponent) {
        return opponent != null && opponent.getActivePokemon() == null && opponent.getBench().isEmpty();
    }

    private boolean checkDeckOutWin(PlayerState opponent) {
        return opponent != null && opponent.getDeck().isEmpty();
    }

    private Optional<VictoryResult> checkSuddenDeath(boolean p1Wins, boolean p2Wins, GameState state, 
        boolean p1Prize, boolean p2Prize, boolean p1Knockout, boolean p2Knockout, boolean p1DeckOut, boolean p2DeckOut) {
        if (p1Wins && p2Wins) {
            return Optional.of(new VictoryResult(null, VictoryType.SUDDEN_DEATH));
        }
        if (p1Wins) {
            VictoryType type = p1Prize ? VictoryType.PRIZES : (p1Knockout ? VictoryType.KNOCKOUT_NO_BENCH : VictoryType.DECK_OUT);
            return Optional.of(new VictoryResult(state.getPlayer1State().getUserId(), type));
        }
        if (p2Wins) {
            VictoryType type = p2Prize ? VictoryType.PRIZES : (p2Knockout ? VictoryType.KNOCKOUT_NO_BENCH : VictoryType.DECK_OUT);
            return Optional.of(new VictoryResult(state.getPlayer2State().getUserId(), type));
        }
        return Optional.empty();
    }
}
