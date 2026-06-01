package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;

public class DrawPhaseState implements TurnPhaseState {

    @Override
    public void onEnter(GameState state) {
        Long activePlayerId = state.getActivePlayerId();
        if (activePlayerId != null) {
            PlayerState activePlayer = state.getPlayerState(activePlayerId);
            activePlayer.drawCard();
        }
    }

    @Override
    public TurnPhaseState nextPhase() {
        // La siguiente fase es la fase principal.
        return new MainPhaseState();
    }

    @Override
    public String getPhaseName() {
        return "DRAW_PHASE";
    }
}
